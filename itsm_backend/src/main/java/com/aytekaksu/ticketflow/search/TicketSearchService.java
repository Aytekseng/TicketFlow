package com.aytekaksu.ticketflow.search;

import com.aytekaksu.ticketflow.config.SecurityUtilsConfig;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ticket search (REQ-FUNC-007). OpenSearch finds the matching ticket ids; the tickets themselves
 * are read from the database so the result always shows their current state.
 * Customers only find their own tickets; staff find all. If OpenSearch is unavailable the same
 * search runs on the database (slower, no word stemming) instead of failing.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class TicketSearchService {

    static final int MAX_RESULTS = 50;

    private final OpenSearchGateway gateway;
    private final TicketRepository ticketRepository;
    private final TicketMapper ticketMapper;

    public List<TicketResponse> search(String query) {
        String text = query == null ? "" : query.trim();
        if (text.length() < 2 || text.length() > 100)
            throw new ValidationException("Arama metni 2 ile 100 karakter arasında olmalıdır.");

        String ownerKeycloakId = SecurityUtilsConfig.isStaff() ? null : SecurityUtilsConfig.getCurrentUserKeycloakId();
        List<Ticket> tickets;
        try {
            tickets = loadInOrder(gateway.search(text, ownerKeycloakId, MAX_RESULTS));
        } catch (RuntimeException ex) {
            log.warn("Search engine unavailable, searching the database instead. Reason: {}", ex.getMessage());
            tickets = searchDatabase(text, ownerKeycloakId);
        }

        // never show someone else's ticket to a customer, even if the index is out of date
        return tickets.stream()
                .filter(t -> ownerKeycloakId == null || ownerKeycloakId.equals(t.getCreatedBy().getKeycloakId()))
                .map(ticketMapper::toResponse)
                .toList();
    }

    private List<Ticket> loadInOrder(List<String> uuids) {
        if (uuids.isEmpty())
            return List.of();
        Map<String, Integer> rank = uuids.stream().distinct()
                .collect(Collectors.toMap(Function.identity(), uuids::indexOf));
        return ticketRepository.findByUuidInWithOwner(rank.keySet()).stream()
                .sorted(Comparator.comparing(t -> rank.get(t.getUuid())))
                .toList();
    }

    private List<Ticket> searchDatabase(String text, String ownerKeycloakId) {
        String plain = text.startsWith("#") ? text.substring(1) : text;
        String pattern = "%" + plain.toLowerCase(Locale.ROOT).replace("\\", "").replace("%", "").replace("_", "") + "%";
        PageRequest page = PageRequest.of(0, MAX_RESULTS);
        return ownerKeycloakId == null
                ? ticketRepository.searchByText(pattern, page)
                : ticketRepository.searchByTextForOwner(pattern, ownerKeycloakId, page);
    }
}
