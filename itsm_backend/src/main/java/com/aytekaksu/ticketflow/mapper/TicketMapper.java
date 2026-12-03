package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.dto.response.ProductSummaryResponse;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import org.mapstruct.*;


@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface TicketMapper {
    Ticket toEntity(CreateTicketRequest request);
    @Mapping(source = "uuid", target = "uuid")
    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "assignedTo", target = "assignedTo")
    @Mapping(source = "slaBreached", target = "slaBreached")
    TicketResponse toResponse(Ticket ticket);

    @Mapping(source = "outOfWarranty", target = "outOfWarranty")
    ProductSummaryResponse toProductSummary(Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "assignedTo", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateTicketFromRequest(UpdateTicketRequest request, @MappingTarget Ticket entity);
}
