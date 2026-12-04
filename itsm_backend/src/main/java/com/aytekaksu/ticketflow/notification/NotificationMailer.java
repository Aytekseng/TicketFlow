package com.aytekaksu.ticketflow.notification;

import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Sends plain text notification mails; failures are logged and reported, never thrown. */
@Log4j2
@Component
public class NotificationMailer {

    private static final Map<Status, String> STATUS_LABELS = Map.of(
            Status.NEW, "Yeni",
            Status.IN_PROGRESS, "İşlemde",
            Status.WAITING_FOR_CUSTOMER, "Müşteri Bekleniyor",
            Status.RESOLVED, "Çözüldü",
            Status.CLOSED, "Kapalı",
            Status.CANCELLED, "İptal Edildi");

    private static final Map<Priority, String> PRIORITY_LABELS = Map.of(
            Priority.LOW, "Düşük",
            Priority.MEDIUM, "Orta",
            Priority.HIGH, "Yüksek");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendUrl;

    public NotificationMailer(JavaMailSender mailSender,
                              @Value("${app.mail.from}") String from,
                              @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl;
    }

    /** @return true if the mail server accepted the message */
    public boolean send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.warn("Notification skipped, recipient has no e-mail address. Subject: {}", subject);
            return false;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body + "\n\n--\nTicketFlow · Bu e-posta otomatik olarak gönderilmiştir.");
        try {
            mailSender.send(message);
            log.info("Notification mail sent. To: {}, Subject: {}", to, subject);
            return true;
        } catch (MailException ex) {
            log.error("Notification mail could not be sent. To: {}, Subject: {}", to, subject, ex);
            return false;
        }
    }

    public String ticketLink(String uuid) {
        return frontendUrl + "/tickets/" + uuid;
    }

    public static String label(Status status) {
        return status == null ? "-" : STATUS_LABELS.get(status);
    }

    public static String label(Priority priority) {
        return priority == null ? "-" : PRIORITY_LABELS.get(priority);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME);
    }

    /** Short ticket number shown in the UI, e.g. #9dc145ae. */
    public static String shortId(String uuid) {
        return "#" + (uuid.length() > 8 ? uuid.substring(0, 8) : uuid);
    }
}
