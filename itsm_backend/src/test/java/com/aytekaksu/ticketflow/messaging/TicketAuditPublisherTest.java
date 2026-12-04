package com.aytekaksu.ticketflow.messaging;

import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEvent.Person;
import com.aytekaksu.ticketflow.event.TicketEventType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketAuditPublisherTest {

    @SuppressWarnings("unchecked")
    KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    JsonMapper jsonMapper = JsonMapper.builder().build();
    ExecutorService sender = Executors.newSingleThreadExecutor();
    TicketAuditPublisher publisher = new TicketAuditPublisher(kafkaTemplate, jsonMapper, "ticket-events", sender);

    /** Waits until the background thread has sent everything that was queued. */
    private void drain() throws InterruptedException {
        publisher.shutdown();
        assertThat(sender.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    }

    TicketEvent event = new TicketEvent(TicketEventType.CANCELLED, "uuid-1", "Yazıcı", Priority.LOW,
            Status.NEW, Status.CANCELLED, LocalDateTime.of(2026, 12, 4, 10, 0),
            new Person(1L, "cem", "Cem Customer", "cem@test.local"),
            new Person(1L, "cem", "Cem Customer", "cem@test.local"), null, LocalDateTime.of(2026, 12, 4, 9, 0));

    @Test void sendsEventAsJsonKeyedByTicket() throws Exception {
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(new CompletableFuture<>());

        publisher.onTicketEvent(event);
        drain();

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("ticket-events"), eq("uuid-1"), json.capture());
        JsonNode node = jsonMapper.readTree(json.getValue());
        assertThat(node.get("type").asString()).isEqualTo("CANCELLED");
        assertThat(node.get("previousStatus").asString()).isEqualTo("NEW");
        assertThat(node.get("actor").get("username").asString()).isEqualTo("cem");
        assertThat(node.get("occurredAt").asString()).isEqualTo("2026-12-04T09:00:00");
    }

    @Test void eventsAreSentInTheOrderTheyHappened() throws Exception {
        TicketEvent created = new TicketEvent(TicketEventType.CREATED, "uuid-1", "Yazıcı", Priority.LOW, null, Status.NEW,
                null, event.actor(), event.owner(), null, LocalDateTime.of(2026, 12, 4, 8, 59));
        // the first send is slow; the second event must still wait for it
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenAnswer(i -> {
            if (i.getArgument(2, String.class).contains("CREATED")) Thread.sleep(200);
            return new CompletableFuture<>();
        });

        publisher.onTicketEvent(created);
        publisher.onTicketEvent(event);
        drain();

        InOrder order = inOrder(kafkaTemplate);
        order.verify(kafkaTemplate).send(eq("ticket-events"), eq("uuid-1"), org.mockito.ArgumentMatchers.contains("\"CREATED\""));
        order.verify(kafkaTemplate).send(eq("ticket-events"), eq("uuid-1"), org.mockito.ArgumentMatchers.contains("\"CANCELLED\""));
    }

    @Test void kafkaUnavailable_doesNotPropagate() throws Exception {
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenThrow(new RuntimeException("broker down"));

        assertThatCode(() -> publisher.onTicketEvent(event)).doesNotThrowAnyException();
        drain();
        verify(kafkaTemplate).send(anyString(), anyString(), anyString());
    }

    @Test void failedDelivery_doesNotPropagate() throws Exception {
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("timeout")));

        assertThatCode(() -> publisher.onTicketEvent(event)).doesNotThrowAnyException();
        drain();
    }
}
