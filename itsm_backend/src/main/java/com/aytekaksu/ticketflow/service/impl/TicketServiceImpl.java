package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.SecurityUtilsConfig;
import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEventType;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.TicketService;
import com.aytekaksu.ticketflow.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Log4j2
@RequiredArgsConstructor
@Service
public class TicketServiceImpl implements TicketService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final ProductRepository productRepository;
    private final TicketMapper ticketMapper;
    private final KieContainer kieContainer;
    private final TicketAccessService ticketAccessService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Allowed manual status changes via the update endpoint.
     * NEW leaves only through assignment (claim/assign -> IN_PROGRESS) or the cancel endpoint.
     * CLOSED and CANCELLED are final.
     */
    private static final Map<Status, Set<Status>> ALLOWED_TRANSITIONS = Map.of(
            Status.NEW, EnumSet.noneOf(Status.class),
            Status.IN_PROGRESS, EnumSet.of(Status.WAITING_FOR_CUSTOMER, Status.RESOLVED),
            Status.WAITING_FOR_CUSTOMER, EnumSet.of(Status.IN_PROGRESS, Status.RESOLVED),
            Status.RESOLVED, EnumSet.of(Status.CLOSED),
            Status.CLOSED, EnumSet.noneOf(Status.class),
            Status.CANCELLED, EnumSet.noneOf(Status.class)
    );

    private static final Set<Status> FINAL_STATUSES = EnumSet.of(Status.CLOSED, Status.CANCELLED);

    @Override
    public List<TicketResponse> getAllTickets() {
        if (SecurityUtilsConfig.isStaff())
            return ticketRepository.findAll().stream().map(ticketMapper::toResponse).toList();

        String currentUserId = SecurityUtilsConfig.getCurrentUserKeycloakId();
        return ticketRepository.findByCreatedByKeycloakId(currentUserId).stream().map(ticketMapper::toResponse).toList();
    }

    @Override
    public TicketResponse getTicketByUuid(String uuid) {
        return ticketMapper.toResponse(ticketAccessService.getAccessibleTicket(uuid));
    }

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        Ticket newTicket = ticketMapper.toEntity(request);
        newTicket.setStatus(Status.NEW);

        User currentUser = userService.getCurrentUser();
        newTicket.setCreatedBy(currentUser);

        if(request.productId() != null)
            newTicket.setProduct(findProductUsableBy(request.productId(), currentUser));

        newTicket.setCreatedAt(LocalDateTime.now());
        fireRules(newTicket);

        Ticket saved = ticketRepository.save(newTicket);
        publish(TicketEventType.CREATED, saved, null, currentUser);
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(String uuid, UpdateTicketRequest request) {
        if(uuid.isEmpty())
            throw new ValidationException("ID boş olamaz!");

        Ticket ticket = ticketAccessService.getAccessibleTicket(uuid);
        User currentUser = userService.getCurrentUser();

        if(FINAL_STATUSES.contains(ticket.getStatus()))
            throw new BusinessRuleViolationException("Kapalı veya iptal edilmiş bir bilet üzerinde değişiklik yapılamaz! Bilet ID: " + uuid);

        Status previousStatus = ticket.getStatus();

        // Every user with access may edit title and description
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());

        // Priority and status are managed by support staff only; standard users' values are ignored
        if(SecurityUtilsConfig.isStaff()){
            if(request.priority() != null && request.priority() != ticket.getPriority()){
                ticket.setPriority(request.priority());
                recalculateSla(ticket);
            }

            if(request.status() != null && request.status() != ticket.getStatus()){
                validateTransition(ticket, request.status());
                log.info("Ticket status changed. UUID: {}, {} -> {}, By user ID: {}", uuid, ticket.getStatus(), request.status(), currentUser.getId());
                ticket.setStatus(request.status());
                if(request.status() == Status.RESOLVED)
                    ticket.setResolvedAt(LocalDateTime.now());
            }
        }

        // Assignment is done only via the claim/assign endpoints; request.assignedToId() is intentionally ignored here
        // The form always sends the full state, so a null productId means "no product"
        ticket.setProduct(resolveProduct(ticket, request.productId(), currentUser));

        Ticket saved = ticketRepository.save(ticket);
        TicketEventType type = saved.getStatus() != previousStatus ? TicketEventType.STATUS_CHANGED : TicketEventType.UPDATED;
        publish(type, saved, previousStatus, currentUser);
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TicketResponse assignTicket(String uuid, Long agentId) {
        User currentUser = userService.getCurrentUser();

        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));

        if(FINAL_STATUSES.contains(ticket.getStatus()) || ticket.getStatus() == Status.RESOLVED)
            throw new BusinessRuleViolationException("Kapalı, çözülmüş veya iptal edilmiş bir bilet atanamaz! Bilet ID: " + uuid);

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Destek uzmanı bulunamadı! ID: " + agentId));

        // The target user's role can only be read from our database (their token is not available)
        if(agent.getRole() != User.Role.ITSM_AGENT)
            throw new ValidationException("Bilet sadece destek uzmanı (ITSM_AGENT) rolündeki bir kullanıcıya atanabilir.");

        if(!agent.isAvailable())
            throw new BusinessRuleViolationException("Bu destek uzmanı şu an müsait değil; bilet atanamaz. Uzman: " + agent.getFullName());

        Status previousStatus = ticket.getStatus();
        ticket.setAssignedTo(agent);
        fireRules(ticket);

        log.info("Ticket assigned. Ticket UUID: {}, Agent ID: {}, Assigned by: {}", uuid, agentId, currentUser.getId());
        Ticket saved = ticketRepository.save(ticket);
        publish(TicketEventType.ASSIGNED, saved, previousStatus, currentUser);
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TicketResponse claimTicket(String uuid) {
        User currentUser = userService.getCurrentUser();

        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));

        if(ticket.getStatus() != Status.NEW || ticket.getAssignedTo() != null)
            throw new BusinessRuleViolationException("Bu bilet havuzda değil: Sadece 'NEW' durumundaki ve kimseye atanmamış biletler üstlenilebilir.");

        if(!currentUser.isAvailable())
            throw new BusinessRuleViolationException("Müsait olmadığınız için havuzdan bilet alamazsınız. Durumunuzu Profil sayfasından değiştirebilirsiniz.");

        ticket.setAssignedTo(currentUser);
        fireRules(ticket);

        log.info("Ticket claimed. Ticket UUID: {}, Agent ID: {}", uuid, currentUser.getId());
        Ticket saved = ticketRepository.save(ticket);
        publish(TicketEventType.CLAIMED, saved, Status.NEW, currentUser);
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TicketResponse cancelTicket(String uuid) {
        Ticket ticket = ticketAccessService.getAccessibleTicket(uuid);
        User currentUser = userService.getCurrentUser();

        if(!ticketAccessService.isOwner(ticket, currentUser) && !SecurityUtilsConfig.isAdmin())
            throw new ForbiddenException("Bileti sadece oluşturan kişi veya admin iptal edebilir.");

        if(FINAL_STATUSES.contains(ticket.getStatus()) || ticket.getStatus() == Status.RESOLVED)
            throw new BusinessRuleViolationException("Çözülmüş, kapalı veya zaten iptal edilmiş bir bilet iptal edilemez! Bilet ID: " + uuid);

        Status previousStatus = ticket.getStatus();
        ticket.setStatus(Status.CANCELLED);

        // Soft delete: the record is kept and the cancellation goes to the Kafka audit log (REQ-FUNC-003)
        log.info("Ticket cancelled. UUID: {}, Previous status: {}, Cancelled by user ID: {}", uuid, previousStatus, currentUser.getId());
        Ticket saved = ticketRepository.save(ticket);
        publish(TicketEventType.CANCELLED, saved, previousStatus, currentUser);
        return ticketMapper.toResponse(saved);
    }

    /** Listeners run only after the transaction commits, so a rolled back change is never announced. */
    private void publish(TicketEventType type, Ticket ticket, Status previousStatus, User actor){
        eventPublisher.publishEvent(TicketEvent.of(type, ticket, previousStatus, actor));
    }

    private void validateTransition(Ticket ticket, Status target){
        Status current = ticket.getStatus();

        if(target == Status.CANCELLED)
            throw new BusinessRuleViolationException("Bilet iptali için iptal işlemini kullanın.");

        if(!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(target)){
            String hint = current == Status.NEW
                    ? " Yeni bir bilet önce bir destek uzmanına atanmalıdır."
                    : " İzin verilen geçişler: " + ALLOWED_TRANSITIONS.get(current);
            throw new BusinessRuleViolationException("Geçersiz durum geçişi: " + current + " -> " + target + "." + hint);
        }

        if(target == Status.IN_PROGRESS && ticket.getAssignedTo() == null)
            throw new BusinessRuleViolationException("Atanmış bir destek uzmanı olmadan bilet 'IN_PROGRESS' durumuna alınamaz.");
    }

    /** Keeps the already linked product without re-checking ownership; null removes it. */
    private Product resolveProduct(Ticket ticket, Long productId, User user){
        if(productId == null)
            return null;
        if(ticket.getProduct() != null && productId.equals(ticket.getProduct().getId()))
            return ticket.getProduct();
        return findProductUsableBy(productId, user);
    }

    /** The SLA target is counted from the creation time, so a priority change moves it accordingly. */
    private void recalculateSla(Ticket ticket){
        ticket.setSlaTargetDate(null);
        ticket.setSlaBreachNotifiedAt(null); // a new target gets its own breach notification
        fireRules(ticket);
    }

    /** Standard users may only link products assigned to them; staff may link any product. */
    private Product findProductUsableBy(Long productId, User user){
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Ürün bulunamadı! ID: " + productId));

        if(!SecurityUtilsConfig.isStaff()){
            boolean ownsProduct = product.getOwner() != null && product.getOwner().getId().equals(user.getId());
            if(!ownsProduct)
                throw new ForbiddenException("Sadece size zimmetli bir ürünü bilete bağlayabilirsiniz.");
        }
        return product;
    }

    private void fireRules(Ticket ticket){
        KieSession kieSession = kieContainer.newKieSession();
        try {
            kieSession.insert(ticket);
            int fired = kieSession.fireAllRules();
            log.info("Business rules applied. Ticket UUID: {}, Rules fired: {}, Priority: {}, Status: {}, SLA target: {}",
                    ticket.getUuid(), fired, ticket.getPriority(), ticket.getStatus(), ticket.getSlaTargetDate());
        } finally {
            kieSession.dispose();
        }
    }
}
