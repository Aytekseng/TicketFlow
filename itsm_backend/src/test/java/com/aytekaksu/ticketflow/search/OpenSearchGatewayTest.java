package com.aytekaksu.ticketflow.search;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Checks the requests sent to OpenSearch against a fake HTTP server. */
class OpenSearchGatewayTest {

    RestClient.Builder builder = RestClient.builder().baseUrl("http://search");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    OpenSearchGateway gateway = new OpenSearchGateway(builder.build(), JsonMapper.builder().build(), "tickets");

    TicketSearchDocument document = new TicketSearchDocument("uuid-1", "Yazıcı çalışmıyor", "Kağıt sıkıştı",
            "NEW", "HIGH", "kc-1", LocalDateTime.of(2026, 12, 5, 10, 0));

    @Test void search_customer_addsOwnerFilter_andReturnsUuidsInOrder() {
        server.expect(requestTo("http://search/tickets/_search")).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"ownerKeycloakId\":\"kc-1\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("title^3")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("title.start^2")))
                .andRespond(withSuccess("""
                        {"hits":{"hits":[{"_source":{"uuid":"b"}},{"_source":{"uuid":"a"}}]}}""", MediaType.APPLICATION_JSON));

        assertThat(gateway.search("yazıcı", "kc-1", 50)).containsExactly("b", "a");
        server.verify();
    }

    @Test void search_staff_hasNoOwnerFilter() {
        server.expect(requestTo("http://search/tickets/_search"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ownerKeycloakId"))))
                .andRespond(withSuccess("{\"hits\":{\"hits\":[]}}", MediaType.APPLICATION_JSON));

        assertThat(gateway.search("yazıcı", null, 50)).isEmpty();
        server.verify();
    }

    @Test void search_shortTicketNumber_alsoMatchesUuidPrefix() {
        server.expect(requestTo("http://search/tickets/_search"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"prefix\":{\"uuid\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"value\":\"9dc145ae\"")))
                .andRespond(withSuccess("{\"hits\":{\"hits\":[]}}", MediaType.APPLICATION_JSON));

        gateway.search("#9DC145AE", null, 50);
        server.verify();
    }

    @Test void search_plainWords_doNotUseUuidPrefix() {
        server.expect(requestTo("http://search/tickets/_search"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("prefix"))))
                .andRespond(withSuccess("{\"hits\":{\"hits\":[]}}", MediaType.APPLICATION_JSON));

        gateway.search("ekran kartı", null, 50);
        server.verify();
    }

    @Test void index_sendsTurkishCharactersAsUtf8() {
        server.expect(requestTo("http://search/tickets/_doc/uuid-1")).andExpect(method(HttpMethod.PUT))
                .andExpect(request -> {
                    byte[] body = ((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsBytes();
                    assertThat(new String(body, StandardCharsets.UTF_8)).contains("Yazıcı çalışmıyor").contains("Kağıt sıkıştı");
                })
                .andRespond(withSuccess());

        gateway.index(document);
        server.verify();
    }

    @Test void createIndexIfMissing_existingIndex_isLeftAlone() {
        server.expect(requestTo("http://search/tickets")).andExpect(method(HttpMethod.HEAD)).andRespond(withSuccess());

        gateway.createIndexIfMissing();
        server.verify();
    }

    @Test void createIndexIfMissing_createsIndexWithStemAndWordStartAnalysis() {
        server.expect(requestTo("http://search/tickets")).andExpect(method(HttpMethod.HEAD))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("http://search/tickets")).andExpect(method(HttpMethod.PUT))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"analyzer\":\"turkish\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"analyzer\":\"tr_word_start\"")))
                .andRespond(withSuccess());

        gateway.createIndexIfMissing();
        server.verify();
    }

    @Test void bulkIndex_reportsFailedTickets() {
        server.expect(requestTo("http://search/_bulk")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"errors":true,"items":[
                          {"index":{"_id":"uuid-1","status":201}},
                          {"index":{"_id":"uuid-2","status":400,"error":{"reason":"bad field"}}}]}""",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gateway.bulkIndex(List.of(document, document)))
                .hasMessageContaining("1 of 2").hasMessageContaining("uuid-2: bad field");
    }

    @Test void bulkIndex_nothingToIndex_sendsNoRequest() {
        gateway.bulkIndex(List.of());
        server.verify();
    }
}
