package com.aytekaksu.ticketflow.dto.response;

/** Product fields shown on a ticket. */
public record ProductSummaryResponse(
    Long id,
    String name,
    String serialNumber,
    boolean outOfWarranty
) {}
