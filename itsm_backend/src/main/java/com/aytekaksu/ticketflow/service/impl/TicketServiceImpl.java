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
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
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
        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));

        String currentUserId = SecurityUtilsConfig.getCurrentUserKeycloakId();

        if (!SecurityUtilsConfig.hasRole("ITSM_ADMIN") &&
            !SecurityUtilsConfig.hasRole("ITSM_MANAGER") &&
            !SecurityUtilsConfig.hasRole("ITSM_AGENT"))
        {
            String ticketOwnerId = ticket.getCreatedBy().getKeycloakId();

            if(!currentUserId.equals(ticketOwnerId))
                throw new BusinessRuleViolationException("Bu bileti görüntülemeye yetkiniz yok!");
        }
        return ticketMapper.toResponse(ticket);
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
        KieSession kieSession = kieContainer.newKieSession();
        kieSession.insert(newTicket);
        kieSession.fireAllRules();
        kieSession.dispose();

        return ticketMapper.toResponse(ticketRepository.save(newTicket));
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(String uuid, UpdateTicketRequest request) {
        if(uuid.isEmpty())
            throw new ValidationException("ID boş olamaz!");

        Ticket currentTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket bulunamadı! ID: " + uuid));

        User currentUser = userService.getCurrentUser();

        if(currentUser.getRole() == User.Role.ITSM_USER){
            if(!currentUser.getKeycloakId().equals(currentTicket.getCreatedBy().getKeycloakId()))
                throw new BusinessRuleViolationException("Bu bileti düzenlemeye yetkiniz yok!");
        }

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
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());

        Ticket currentTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        currentTicket.setAssignedTo(agent);

        KieSession kieSession = kieContainer.newKieSession();
        kieSession.insert(currentTicket);
        kieSession.fireAllRules();
        kieSession.dispose();

        return ticketMapper.toResponse(ticketRepository.save(currentTicket));
    }

    @Override
    @Transactional
    public TicketResponse claimTicket(String uuid) {
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() != User.Role.ITSM_AGENT)
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());

        Ticket currentTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        currentTicket.setAssignedTo(currentUser);

        KieSession kieSession = kieContainer.newKieSession();
        kieSession.insert(currentTicket);
        kieSession.fireAllRules();
        kieSession.dispose();

        return ticketMapper.toResponse(ticketRepository.save(currentTicket));
    }
}
