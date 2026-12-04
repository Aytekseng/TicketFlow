package com.aytekaksu.ticketflow.notification;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificationMailerTest {

    JavaMailSender mailSender = mock(JavaMailSender.class);
    NotificationMailer mailer = new NotificationMailer(mailSender, "TicketFlow <no-reply@test.local>", "http://app");

    @Test void send_buildsMessageWithSenderAndFooter() {
        assertThat(mailer.send("cem@test.local", "Konu", "Gövde")).isTrue();

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getFrom()).isEqualTo("TicketFlow <no-reply@test.local>");
        assertThat(message.getValue().getTo()).containsExactly("cem@test.local");
        assertThat(message.getValue().getText()).startsWith("Gövde").contains("otomatik olarak gönderilmiştir");
    }

    @Test void mailServerError_isReportedNotThrown() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(mailer.send("cem@test.local", "Konu", "Gövde")).isFalse();
    }

    @Test void blankRecipient_isSkipped() {
        assertThat(mailer.send(" ", "Konu", "Gövde")).isFalse();
        verifyNoInteractions(mailSender);
    }

    @Test void ticketLinkAndShortId() {
        assertThat(mailer.ticketLink("abc")).isEqualTo("http://app/tickets/abc");
        assertThat(NotificationMailer.shortId("9dc145ae-997e-4234")).isEqualTo("#9dc145ae");
    }
}
