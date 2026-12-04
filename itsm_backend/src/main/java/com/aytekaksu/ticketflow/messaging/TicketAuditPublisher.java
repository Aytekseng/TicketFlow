package com.aytekaksu.ticketflow.messaging;

import com.aytekaksu.ticketflow.event.TicketEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Writes every ticket event to Kafka as a JSON audit record (REQ-FUNC-003, REQ-NF-004).
 * Fire-and-forget: it runs after the commit and a Kafka failure is only logged, so it never
 * fails or slows down the ticket operation itself.
 * Events are handed to a single background thread, which keeps them in the order they happened
 * (a pool of threads could send "CANCELLED" before "CREATED") while the request returns at once.
 */
@Log4j2
@Component
public class TicketAuditPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final String topic;
    private final ExecutorService sender;

    @Autowired
    public TicketAuditPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper,
                                @Value("${app.kafka.ticket-events-topic}") String topic) {
        this(kafkaTemplate, jsonMapper, topic, Executors.newSingleThreadExecutor(r -> new Thread(r, "kafka-audit")));
    }

    TicketAuditPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper, String topic,
                         ExecutorService sender) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topic = topic;
        this.sender = sender;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketEvent(TicketEvent event) {
        sender.execute(() -> send(event));
    }

    private void send(TicketEvent event) {
        try {
            // keyed by ticket: Kafka keeps the events of one ticket in one partition, in order
            kafkaTemplate.send(topic, event.ticketUuid(), jsonMapper.writeValueAsString(event))
                    .whenComplete((result, ex) -> {
                        if (ex != null)
                            log.error("Audit event could not be sent to Kafka. Type: {}, Ticket: {}", event.type(), event.ticketUuid(), ex);
                        else
                            log.debug("Audit event sent. Type: {}, Ticket: {}, Offset: {}", event.type(), event.ticketUuid(),
                                    result.getRecordMetadata().offset());
                    });
        } catch (RuntimeException ex) {
            log.error("Audit event could not be sent to Kafka. Type: {}, Ticket: {}", event.type(), event.ticketUuid(), ex);
        }
    }

    @PreDestroy
    void shutdown() {
        sender.shutdown();
    }
}
