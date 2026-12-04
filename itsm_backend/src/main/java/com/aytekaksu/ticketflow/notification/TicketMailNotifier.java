package com.aytekaksu.ticketflow.notification;

import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEvent.Person;
import com.aytekaksu.ticketflow.event.TicketEventType;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;

import static com.aytekaksu.ticketflow.notification.NotificationMailer.format;
import static com.aytekaksu.ticketflow.notification.NotificationMailer.label;
import static com.aytekaksu.ticketflow.notification.NotificationMailer.shortId;

/**
 * E-mail notifications for ticket changes (REQ-FUNC-006). Runs after the commit on a separate
 * thread. Nobody is notified about an action they performed themselves.
 */
@Component
@RequiredArgsConstructor
public class TicketMailNotifier {

    private final NotificationMailer mailer;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketEvent(TicketEvent event) {
        switch (event.type()) {
            case STATUS_CHANGED -> notifyOwnerAboutStatus(event);
            case ASSIGNED, CLAIMED -> {
                notifyOwnerAboutAssignment(event);
                if (event.type() == TicketEventType.ASSIGNED)
                    notifyAssignee(event);
            }
            case CANCELLED -> notifyOwnerAboutCancellation(event);
            default -> { /* CREATED, UPDATED: no mail */ }
        }
    }

    private void notifyOwnerAboutStatus(TicketEvent event) {
        if (isSelf(event.owner(), event.actor())) return;
        mailer.send(event.owner().email(),
                "Biletinizin durumu güncellendi: " + label(event.status()) + " " + shortId(event.ticketUuid()),
                greeting(event.owner())
                        + "\"" + event.title() + "\" başlıklı biletinizin durumu değişti.\n\n"
                        + "Önceki durum: " + label(event.previousStatus()) + "\n"
                        + "Yeni durum:   " + label(event.status()) + "\n"
                        + "İşlemi yapan: " + name(event.actor()) + "\n\n"
                        + "Bileti görüntüle: " + mailer.ticketLink(event.ticketUuid()));
    }

    private void notifyOwnerAboutAssignment(TicketEvent event) {
        if (event.assignee() == null || isSelf(event.owner(), event.actor())) return;
        mailer.send(event.owner().email(),
                "Biletiniz bir destek uzmanına atandı " + shortId(event.ticketUuid()),
                greeting(event.owner())
                        + "\"" + event.title() + "\" başlıklı biletiniz işleme alındı.\n\n"
                        + "Destek uzmanı: " + name(event.assignee()) + "\n"
                        + "Durum: " + label(event.status()) + "\n\n"
                        + "Bileti görüntüle: " + mailer.ticketLink(event.ticketUuid()));
    }

    private void notifyAssignee(TicketEvent event) {
        if (event.assignee() == null || isSelf(event.assignee(), event.actor())) return;
        mailer.send(event.assignee().email(),
                "Size yeni bir bilet atandı " + shortId(event.ticketUuid()),
                greeting(event.assignee())
                        + name(event.actor()) + " size yeni bir bilet atadı.\n\n"
                        + "Başlık:    " + event.title() + "\n"
                        + "Öncelik:   " + label(event.priority()) + "\n"
                        + "SLA hedefi: " + format(event.slaTargetDate()) + "\n"
                        + "Açan:      " + name(event.owner()) + "\n\n"
                        + "Bileti görüntüle: " + mailer.ticketLink(event.ticketUuid()));
    }

    private void notifyOwnerAboutCancellation(TicketEvent event) {
        if (isSelf(event.owner(), event.actor())) return;
        mailer.send(event.owner().email(),
                "Biletiniz iptal edildi " + shortId(event.ticketUuid()),
                greeting(event.owner())
                        + "\"" + event.title() + "\" başlıklı biletiniz " + name(event.actor()) + " tarafından iptal edildi.\n\n"
                        + "Bileti görüntüle: " + mailer.ticketLink(event.ticketUuid()));
    }

    private static boolean isSelf(Person person, Person actor) {
        return person != null && actor != null && Objects.equals(person.id(), actor.id());
    }

    private static String greeting(Person person) {
        return "Merhaba " + name(person) + ",\n\n";
    }

    private static String name(Person person) {
        if (person == null) return "-";
        return person.fullName() != null ? person.fullName() : person.username();
    }
}
