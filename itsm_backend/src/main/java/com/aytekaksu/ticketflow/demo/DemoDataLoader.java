package com.aytekaksu.ticketflow.demo;

import com.aytekaksu.ticketflow.entity.Comment;
import com.aytekaksu.ticketflow.entity.Comment.CommentType;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.entity.User.Role;
import com.aytekaksu.ticketflow.entity.Worklog;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Sample data for a fresh installation, so the screens are not empty on first start.
 * Active only with the "demo" profile, and only when the database has no users and no tickets,
 * so it never touches an existing installation. The users match the demo accounts in
 * keycloak/itsm_realm.json by their Keycloak id.
 */
@Log4j2
@Component
@Profile("demo")
@RequiredArgsConstructor
public class DemoDataLoader implements ApplicationRunner {

    /** Keycloak ids of the demo accounts (keycloak/itsm_realm.json). */
    static final String CUSTOMER_ID = "d3a10001-0000-4000-8000-000000000001";
    static final String AGENT_ID = "d3a10001-0000-4000-8000-000000000002";
    static final String MANAGER_ID = "d3a10001-0000-4000-8000-000000000003";
    static final String ADMIN_ID = "d3a10001-0000-4000-8000-000000000004";

    /** SLA hours per priority, the same as rules/sla-rules.drl. */
    private static final Map<Priority, Integer> SLA_HOURS = Map.of(Priority.HIGH, 4, Priority.MEDIUM, 24, Priority.LOW, 48);

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final WorklogRepository worklogRepository;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0 || ticketRepository.count() > 0) {
            log.info("Demo data skipped: the database already has data.");
            return;
        }
        LocalDateTime now = LocalDateTime.now();

        User customer = user(CUSTOMER_ID, "demo.customer", "Deniz Yılmaz", Role.ITSM_USER);
        User agent = user(AGENT_ID, "demo.agent", "Ece Kaya", Role.ITSM_AGENT);
        user(MANAGER_ID, "demo.manager", "Murat Demir", Role.ITSM_MANAGER);
        user(ADMIN_ID, "demo.admin", "Selin Aydın", Role.ITSM_ADMIN);

        Product laptop = product("Dell Latitude 5440", "DL5440-0001", "Dizüstü Bilgisayar", Product.Status.ACTIVE,
                now.minusYears(1), now.plusYears(2), customer);
        Product printer = product("HP LaserJet Pro M404", "HPLJ-M404-0002", "Yazıcı", Product.Status.FAULTY,
                now.minusYears(3), now.minusYears(1), customer);
        Product monitor = product("Dell P2422H", "DP2422H-0003", "Monitör", Product.Status.ACTIVE,
                now.minusMonths(8), now.plusMonths(16), customer);

        // open and past its SLA: the breach job alerts the manager and the agent on startup
        Ticket paperJam = ticket("Yazıcı kağıt sıkıştırıyor",
                "Muhasebe katındaki yazıcı her çıktıda kağıt sıkıştırıyor, acil çıktı almamız gerekiyor.",
                Priority.HIGH, Status.IN_PROGRESS, customer, agent, printer, now.minusHours(6), null);
        comment(paperJam, agent, CommentType.EXTERNAL, "Kağıt yolunu ve toneri kontrol ediyorum, gün içinde dönüş yapacağım.", now.minusHours(5));
        comment(paperJam, agent, CommentType.INTERNAL, "Cihazın garantisi bitmiş, silindir değişimi için parça siparişi gerekebilir.", now.minusHours(4));
        worklog(paperJam, agent, 30, "Kağıt yolu temizlendi, sorun devam ediyor.", now.minusHours(4));

        ticket("VPN bağlantısı sık sık kopuyor",
                "Evden çalışırken VPN bağlantısı yaklaşık yarım saatte bir kopuyor.",
                Priority.MEDIUM, Status.NEW, customer, null, laptop, now.minusHours(2), null);

        Ticket flicker = ticket("Monitörde görüntü titremesi",
                "Monitör açıldıktan birkaç dakika sonra görüntü titremeye başlıyor.",
                Priority.LOW, Status.WAITING_FOR_CUSTOMER, customer, agent, monitor, now.minusDays(1), null);
        comment(flicker, agent, CommentType.EXTERNAL, "HDMI kablosunu değiştirip tekrar dener misiniz? Sonucu buradan yazabilirsiniz.", now.minusHours(20));
        worklog(flicker, agent, 15, "Uzaktan sürücü kontrolü yapıldı.", now.minusHours(20));

        Ticket outlook = ticket("Outlook sürekli şifre istiyor",
                "Şifremi değiştirdikten sonra Outlook her açılışta şifre soruyor.",
                Priority.MEDIUM, Status.RESOLVED, customer, agent, laptop, now.minusDays(3), now.minusDays(3).plusHours(5));
        comment(outlook, agent, CommentType.EXTERNAL, "Kayıtlı kimlik bilgileri temizlendi, sorun çözüldü.", now.minusDays(3).plusHours(5));
        worklog(outlook, agent, 45, "Kimlik bilgisi yöneticisi temizlendi, profil yeniden oluşturuldu.", now.minusDays(3).plusHours(5));

        Ticket slowBoot = ticket("Bilgisayar çok yavaş açılıyor",
                "Bilgisayarın açılması 10 dakikayı buluyor.",
                Priority.HIGH, Status.RESOLVED, customer, agent, laptop, now.minusDays(2), now.minusDays(2).plusHours(6));
        worklog(slowBoot, agent, 90, "Başlangıç programları azaltıldı, disk denetimi yapıldı.", now.minusDays(2).plusHours(6));

        Ticket license = ticket("Yeni yazılım lisansı talebi",
                "Proje için bir adet çizim programı lisansına ihtiyacım var.",
                Priority.LOW, Status.CLOSED, customer, agent, null, now.minusDays(6), now.minusDays(5));
        worklog(license, agent, 20, "Lisans atandı ve kurulum yapıldı.", now.minusDays(5));

        ticket("Yanlışlıkla açılan talep", "Bu talep yanlışlıkla açıldı.",
                Priority.LOW, Status.CANCELLED, customer, null, null, now.minusDays(4), null);

        log.info("Demo data loaded: 4 users, 3 products, 7 tickets.");
    }

    private User user(String keycloakId, String username, String fullName, Role role) {
        return userRepository.save(User.builder().keycloakId(keycloakId).username(username).fullName(fullName)
                .email(username + "@ticketflow.local").role(role).build());
    }

    private Product product(String name, String serial, String type, Product.Status status,
                            LocalDateTime purchased, LocalDateTime warrantyEnd, User owner) {
        return productRepository.save(Product.builder().name(name).serialNumber(serial).productType(type).status(status)
                .purchaseDate(purchased).warrantyEndDate(warrantyEnd).owner(owner).build());
    }

    private Ticket ticket(String title, String description, Priority priority, Status status, User owner,
                          User assignee, Product product, LocalDateTime createdAt, LocalDateTime resolvedAt) {
        Ticket ticket = ticketRepository.saveAndFlush(Ticket.builder().title(title).description(description)
                .priority(priority).status(status).createdBy(owner).assignedTo(assignee).product(product)
                .slaTargetDate(createdAt.plusHours(SLA_HOURS.get(priority))).resolvedAt(resolvedAt).build());
        backdate("tickets", ticket.getId(), createdAt);
        return ticket;
    }

    private void comment(Ticket ticket, User author, CommentType type, String content, LocalDateTime at) {
        Comment comment = commentRepository.saveAndFlush(Comment.builder().ticket(ticket).user(author).type(type).content(content).build());
        backdate("comments", comment.getId(), at);
    }

    private void worklog(Ticket ticket, User agent, long minutes, String description, LocalDateTime at) {
        Worklog worklog = worklogRepository.saveAndFlush(Worklog.builder().ticket(ticket).agent(agent)
                .timeSpent(minutes).description(description).build());
        backdate("worklogs", worklog.getId(), at);
    }

    /** created_at is set by Hibernate on insert; sample records get a realistic past time instead. */
    private void backdate(String table, Long id, LocalDateTime createdAt) {
        jdbcTemplate.update("update " + table + " set created_at = ? where id = ?", createdAt, id);
    }
}
