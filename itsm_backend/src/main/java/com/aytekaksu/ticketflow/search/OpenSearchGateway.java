package com.aytekaksu.ticketflow.search;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Thin client for the OpenSearch REST API (index, bulk, search).
 * Uses Spring's RestClient so no extra search library is needed. Short timeouts keep a slow
 * or stopped OpenSearch from holding up a request; callers decide what to do on failure.
 */
@Log4j2
@Component
public class OpenSearchGateway {

    /** Short ticket numbers as shown in e-mails ("#9dc145ae") or a full uuid. */
    private static final Pattern TICKET_NUMBER = Pattern.compile("[0-9a-f][0-9a-f-]{3,35}");

    private final RestClient client;
    private final JsonMapper jsonMapper;
    private final String index;

    @Autowired
    public OpenSearchGateway(JsonMapper jsonMapper,
                             @Value("${app.search.url}") String url,
                             @Value("${app.search.index}") String index) {
        this(RestClient.builder().baseUrl(url).requestFactory(requestFactory()).build(), jsonMapper, index);
    }

    OpenSearchGateway(RestClient client, JsonMapper jsonMapper, String index) {
        this.client = client;
        this.jsonMapper = jsonMapper;
        this.index = index;
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }

    /**
     * Creates the index if it does not exist yet. Title and description are indexed twice:
     * <ul>
     *   <li>with the built-in Turkish analyzer (word stems: "çöktü" finds "çökmesi"), and</li>
     *   <li>as word beginnings ("yazıcı" finds "yazıcılar"), because the Turkish stemmer is not
     *       consistent for every word ("yazıcı" becomes "yazıç" but "yazıcılar" becomes "yazıcı").</li>
     * </ul>
     * Both use Turkish lower-casing (I -> ı, İ -> i).
     */
    public void createIndexIfMissing() {
        HttpStatusCode status = client.head().uri("/{index}", index)
                .exchange((request, response) -> response.getStatusCode());
        if (status.is2xxSuccessful())
            return;

        Map<String, Object> analysis = Map.of(
                "filter", Map.of(
                        "tr_lowercase", Map.of("type", "lowercase", "language", "turkish"),
                        "word_start", Map.of("type", "edge_ngram", "min_gram", 2, "max_gram", 20)),
                "analyzer", Map.of(
                        "tr_word_start", Map.of("type", "custom", "tokenizer", "standard",
                                "filter", List.of("apostrophe", "tr_lowercase", "word_start")),
                        "tr_plain", Map.of("type", "custom", "tokenizer", "standard",
                                "filter", List.of("apostrophe", "tr_lowercase"))));
        Map<String, Object> text = Map.of("type", "text", "analyzer", "turkish",
                "fields", Map.of("start", Map.of("type", "text", "analyzer", "tr_word_start", "search_analyzer", "tr_plain")));
        Map<String, Object> keyword = Map.of("type", "keyword");
        Map<String, Object> properties = Map.of(
                "uuid", keyword, "title", text, "description", text, "status", keyword,
                "priority", keyword, "ownerKeycloakId", keyword, "createdAt", Map.of("type", "date"));
        Map<String, Object> body = Map.of("settings", Map.of("analysis", analysis), "mappings", Map.of("properties", properties));
        client.put().uri("/{index}", index).contentType(MediaType.APPLICATION_JSON)
                .body(json(body)).retrieve().toBodilessEntity();
        log.info("Search index created: {}", index);
    }

    /** JSON as UTF-8 bytes; a String body would be sent as ISO-8859-1 and break Turkish characters. */
    private byte[] json(Object value) {
        return jsonMapper.writeValueAsBytes(value);
    }

    public void index(TicketSearchDocument document) {
        client.put().uri("/{index}/_doc/{id}", index, document.uuid()).contentType(MediaType.APPLICATION_JSON)
                .body(json(document)).retrieve().toBodilessEntity();
    }

    /** Indexes many tickets in one request (newline-delimited JSON). */
    public void bulkIndex(List<TicketSearchDocument> documents) {
        if (documents.isEmpty())
            return;
        StringBuilder body = new StringBuilder();
        for (TicketSearchDocument document : documents) {
            body.append(jsonMapper.writeValueAsString(Map.of("index", Map.of("_index", index, "_id", document.uuid()))))
                .append('\n').append(jsonMapper.writeValueAsString(document)).append('\n');
        }
        JsonNode result = client.post().uri("/_bulk").contentType(MediaType.parseMediaType("application/x-ndjson"))
                .body(body.toString().getBytes(StandardCharsets.UTF_8)).retrieve().body(JsonNode.class);
        if (result != null && result.path("errors").asBoolean()) {
            List<String> reasons = new ArrayList<>();
            result.path("items").forEach(item -> {
                JsonNode error = item.path("index").path("error");
                if (!error.isMissingNode())
                    reasons.add(item.path("index").path("_id").asString() + ": " + error.path("reason").asString());
            });
            throw new IllegalStateException(reasons.size() + " of " + documents.size()
                    + " tickets could not be indexed. First error: " + reasons.get(0));
        }
    }

    /**
     * Full-text search in title (weighted higher) and description - by word stem (typos allowed)
     * or by word beginning - plus ticket number prefix.
     * @param ownerKeycloakId when not null, only this user's tickets are returned
     * @return matching ticket uuids, best match first
     */
    public List<String> search(String text, String ownerKeycloakId, int limit) {
        List<Object> should = new ArrayList<>();
        should.add(Map.of("multi_match", Map.of("query", text, "fields", List.of("title^3", "description"),
                "fuzziness", "AUTO")));
        should.add(Map.of("multi_match", Map.of("query", text, "fields", List.of("title.start^2", "description.start"),
                "operator", "and")));
        String number = text.startsWith("#") ? text.substring(1).toLowerCase(Locale.ROOT) : text.toLowerCase(Locale.ROOT);
        if (TICKET_NUMBER.matcher(number).matches())
            should.add(Map.of("prefix", Map.of("uuid", Map.of("value", number, "boost", 10))));

        Map<String, Object> bool = new LinkedHashMap<>();
        bool.put("should", should);
        bool.put("minimum_should_match", 1);
        if (ownerKeycloakId != null)
            bool.put("filter", List.of(Map.of("term", Map.of("ownerKeycloakId", ownerKeycloakId))));

        Map<String, Object> query = Map.of("size", limit, "_source", List.of("uuid"), "query", Map.of("bool", bool));
        JsonNode result = client.post().uri("/{index}/_search", index).contentType(MediaType.APPLICATION_JSON)
                .body(json(query)).retrieve().body(JsonNode.class);

        List<String> uuids = new ArrayList<>();
        if (result != null)
            result.path("hits").path("hits").forEach(hit -> uuids.add(hit.path("_source").path("uuid").asString()));
        return uuids;
    }
}
