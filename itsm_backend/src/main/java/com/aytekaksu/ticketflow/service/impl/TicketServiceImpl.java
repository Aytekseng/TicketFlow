package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.SecurityUtilsConfig;
import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ErrorCode;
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
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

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

    @Override
    public List<TicketResponse> getAllTickets() {
        if (SecurityUtilsConfig.hasRole("ITSM_ADMIN") ||
                SecurityUtilsConfig.hasRole("ITSM_MANAGER") ||
                SecurityUtilsConfig.hasRole("ITSM_AGENT"))
        {
            return ticketRepository.findAll().stream().map(ticketMapper::toResponse).toList();
        }
        else{
            String currentUserId = SecurityUtilsConfig.getCurrentUserKeycloakId();
            return ticketRepository.findByCreatedByKeycloakId(currentUserId).stream().map(ticketMapper::toResponse).toList();
        }

    }

    @Override
    public TicketResponse getTicketByUuid(String uuid) {
        return ticketMapper.toResponse(ticketAccessService.getAccessibleTicket(uuid));
    }

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        Ticket newTicket = ticketMapper.toEntity(request);

        newTicket.setStatus(Ticket.Status.NEW);

        String currentUserId = SecurityUtilsConfig.getCurrentUserKeycloakId();
        User currentUser = userRepository.findByKeycloakId(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı! ID: " + currentUserId));
        newTicket.setCreatedBy(currentUser);

        if(request.productId() != null){
            Product currentProduct = productRepository.findById(request.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ürün bulunamadı! ID: " + request.productId()));
            newTicket.setProduct(currentProduct);
        }

        newTicket.setCreatedAt(LocalDateTime.now());
        fireRules(newTicket);

        return ticketMapper.toResponse(ticketRepository.save(newTicket));
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(String uuid, UpdateTicketRequest request) {
        if(uuid.isEmpty())
            throw new ValidationException("ID boş olamaz!");

        Ticket currentTicket = ticketAccessService.getAccessibleTicket(uuid);
        User currentUser = userService.getCurrentUser();

        if(currentTicket.getStatus() == Ticket.Status.RESOLVED || currentTicket.getStatus() == Ticket.Status.CLOSED)
            throw new BusinessRuleViolationException("Kapalı veya çözülmüş bir ticket güncellenemez!");

        if(currentUser.getRole() == User.Role.ITSM_USER){
            Long assignedAgentId = (currentTicket.getAssignedTo() != null)
                    ? currentTicket.getAssignedTo().getId()
                    : null;

            request = new UpdateTicketRequest(
                    request.title(),
                    currentTicket.getPriority(),
                    currentTicket.getStatus(),
                    request.description(),
                    assignedAgentId,
                    request.productId()
            );
        }

        ticketMapper.updateTicketFromRequest(request,currentTicket);

        if(request.productId() != null){
            Product product = productRepository.findById(request.productId())
                    .orElseThrow(()-> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));
            currentTicket.setProduct(product);
        }

        return ticketMapper.toResponse(ticketRepository.save(currentTicket));
    }

    @Override
    @Transactional
    public TicketResponse assignTicket(String uuid, Long agentId) {
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() != User.Role.ITSM_MANAGER)
            throw new ForbiddenException("Bilet atamasını sadece yöneticiler yapabilir.");

        Ticket currentTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));

        if(isFinalStatus(currentTicket.getStatus()))
            throw new BusinessRuleViolationException("Kapalı veya çözülmüş bir bilet atanamaz! Bilet ID: " + uuid);

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Destek uzmanı bulunamadı! ID: " + agentId));

        if(agent.getRole() != User.Role.ITSM_AGENT)
            throw new ValidationException("Bilet sadece destek uzmanı (ITSM_AGENT) rolündeki bir kullanıcıya atanabilir.");

        currentTicket.setAssignedTo(agent);
        fireRules(currentTicket);

        log.info("Ticket assigned. Ticket UUID: {}, Agent ID: {}, Assigned by: {}", uuid, agentId, currentUser.getId());
        return ticketMapper.toResponse(ticketRepository.save(currentTicket));
    }

    @Override
    @Transactional
    public TicketResponse claimTicket(String uuid) {
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() != User.Role.ITSM_AGENT)
            throw new ForbiddenException("Havuzdan bilet alma işlemini sadece destek uzmanları yapabilir.");

        Ticket currentTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));

        if(currentTicket.getStatus() != Ticket.Status.NEW || currentTicket.getAssignedTo() != null)
            throw new BusinessRuleViolationException("Bu bilet havuzda değil: Sadece 'NEW' durumundaki ve kimseye atanmamış biletler üstlenilebilir.");

        currentTicket.setAssignedTo(currentUser);
        fireRules(currentTicket);

        log.info("Ticket claimed. Ticket UUID: {}, Agent ID: {}", uuid, currentUser.getId());
        return ticketMapper.toResponse(ticketRepository.save(currentTicket));
    }

    private boolean isFinalStatus(Ticket.Status status){
        return status == Ticket.Status.RESOLVED || status == Ticket.Status.CLOSED;
    }

    private void fireRules(Ticket ticket){
        KieSession kieSession = kieContainer.newKieSession();
        try {
            kieSession.insert(ticket);
            kieSession.fireAllRules();
        } finally {
            kieSession.dispose();
        }
    }
}
