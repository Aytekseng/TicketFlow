package com.aytekaksu.ticketflow.notification;

import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEvent.Person;
import com.aytekaksu.ticketflow.event.TicketEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TicketMailNotifierTest {

    NotificationMailer mailer = mock(NotificationMailer.class);
    TicketMailNotifier notifier = new TicketMailNotifier(mailer);

    Person owner = new Person(1L, "cem", "Cem Customer", "cem@test.local");
    Person agent = new Person(10L, "ayse", "Ayşe Agent", "ayse@test.local");
    Person manager = new Person(20L, "mert", "Mert Manager", "mert@test.local");
    Person admin = new Person(30L, "ali", "Ali Admin", "ali@test.local");

    @BeforeEach void link() {
        when(mailer.ticketLink(anyString())).thenAnswer(i -> "http://app/tickets/" + i.getArgument(0));
    }

    private TicketEvent event(TicketEventType type, Status previous, Status status, Person actor, Person assignee) {
        return new TicketEvent(type, "abcdef12-3456", "Yazıcı çalışmıyor", Priority.HIGH, previous, status,
                LocalDateTime.of(2026, 12, 4, 18, 30), actor, owner, assignee, LocalDateTime.now());
    }

    @Test void statusChange_mailsTheOwnerWithOldAndNewStatus() {
        notifier.onTicketEvent(event(TicketEventType.STATUS_CHANGED, Status.IN_PROGRESS, Status.RESOLVED, agent, agent));

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(eq("cem@test.local"), subject.capture(), body.capture());
        assertThat(subject.getValue()).contains("Çözüldü").contains("#abcdef12");
        assertThat(body.getValue()).contains("Önceki durum: İşlemde").contains("Yeni durum:   Çözüldü")
                .contains("http://app/tickets/abcdef12-3456");
    }

    @Test void assignmentByManager_mailsOwnerAndAssignedAgent() {
        notifier.onTicketEvent(event(TicketEventType.ASSIGNED, Status.NEW, Status.IN_PROGRESS, manager, agent));

        verify(mailer).send(eq("cem@test.local"), anyString(), anyString());
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(eq("ayse@test.local"), anyString(), body.capture());
        assertThat(body.getValue()).contains("Mert Manager size yeni bir bilet atadı").contains("04.12.2026 18:30");
    }

    @Test void claim_mailsOnlyTheOwner_notTheAgentWhoClaimedIt() {
        notifier.onTicketEvent(event(TicketEventType.CLAIMED, Status.NEW, Status.IN_PROGRESS, agent, agent));

        verify(mailer).send(eq("cem@test.local"), anyString(), anyString());
        verify(mailer, never()).send(eq("ayse@test.local"), anyString(), anyString());
    }

    @Test void cancellation_mailsOwnerOnlyWhenSomeoneElseCancelled() {
        notifier.onTicketEvent(event(TicketEventType.CANCELLED, Status.NEW, Status.CANCELLED, owner, null));
        verify(mailer, never()).send(anyString(), anyString(), anyString());

        notifier.onTicketEvent(event(TicketEventType.CANCELLED, Status.NEW, Status.CANCELLED, admin, null));
        verify(mailer).send(eq("cem@test.local"), anyString(), anyString());
    }

    @Test void createdAndUpdated_sendNoMail() {
        notifier.onTicketEvent(event(TicketEventType.CREATED, null, Status.NEW, owner, null));
        notifier.onTicketEvent(event(TicketEventType.UPDATED, Status.NEW, Status.NEW, owner, null));
        verifyNoInteractions(mailer);
    }
}
