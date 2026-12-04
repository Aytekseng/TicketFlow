package com.aytekaksu.ticketflow.notification;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.aytekaksu.ticketflow.notification.NotificationMailer.format;
import static com.aytekaksu.ticketflow.notification.NotificationMailer.label;
import static com.aytekaksu.ticketflow.notification.NotificationMailer.shortId;

/**
 * Periodically finds open tickets past their SLA target and e-mails the managers (one summary)
 * and the assigned agents (REQ-FUNC-006). Each breach is reported once; if the managers could
 * not be notified the tickets stay unmarked and are retried on the next run.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class SlaBreachNotifier {

    private static final Set<Status> OPEN_STATUSES = EnumSet.of(Status.NEW, Status.IN_PROGRESS, Status.WAITING_FOR_CUSTOMER);

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationMailer mailer;

    @Scheduled(initialDelayString = "${app.sla.initial-delay}", fixedDelayString = "${app.sla.check-interval}")
    @Transactional
    public void notifyBreaches() {
        LocalDateTime now = LocalDateTime.now();
        List<Ticket> breaches = ticketRepository.findUnnotifiedSlaBreaches(OPEN_STATUSES, now);
        if (breaches.isEmpty())
            return;

        List<User> managers = userRepository.findByRoleOrderByFullNameAsc(User.Role.ITSM_MANAGER);
        if (managers.isEmpty()) {
            log.warn("{} SLA breach(es) found but there is no manager to notify.", breaches.size());
            return;
        }

        String summary = summaryBody(breaches);
        String subject = "SLA uyarısı: " + breaches.size() + " bilet hedef süreyi aştı";
        boolean managerNotified = false;
        for (User manager : managers)
            managerNotified |= mailer.send(manager.getEmail(), subject, "Merhaba " + manager.getFullName() + ",\n\n" + summary);

        if (!managerNotified) {
            log.warn("SLA breach mails could not be delivered; {} ticket(s) will be retried.", breaches.size());
            return;
        }

        for (Ticket ticket : breaches) {
            if (ticket.getAssignedTo() != null)
                mailer.send(ticket.getAssignedTo().getEmail(),
                        "SLA süresi aşıldı " + shortId(ticket.getUuid()),
                        "Merhaba " + ticket.getAssignedTo().getFullName() + ",\n\n"
                                + "Size atanmış \"" + ticket.getTitle() + "\" başlıklı biletin SLA hedef süresi doldu.\n\n"
                                + "SLA hedefi: " + format(ticket.getSlaTargetDate()) + "\n"
                                + "Öncelik:    " + label(ticket.getPriority()) + "\n\n"
                                + "Bileti görüntüle: " + mailer.ticketLink(ticket.getUuid()));
            ticket.setSlaBreachNotifiedAt(now);
        }
        log.info("SLA breach notification sent for {} ticket(s) to {} manager(s).", breaches.size(), managers.size());
    }

    private String summaryBody(List<Ticket> breaches) {
        StringBuilder body = new StringBuilder("Aşağıdaki açık biletlerin SLA hedef süresi doldu:\n\n");
        for (Ticket ticket : breaches) {
            body.append("• ").append(shortId(ticket.getUuid())).append("  ").append(ticket.getTitle()).append('\n')
                .append("  Öncelik: ").append(label(ticket.getPriority()))
                .append(" · Durum: ").append(label(ticket.getStatus()))
                .append(" · SLA hedefi: ").append(format(ticket.getSlaTargetDate()))
                .append(" · Uzman: ").append(ticket.getAssignedTo() == null ? "atanmadı" : ticket.getAssignedTo().getFullName())
                .append('\n')
                .append("  ").append(mailer.ticketLink(ticket.getUuid())).append("\n\n");
        }
        return body.toString().stripTrailing();
    }
}
