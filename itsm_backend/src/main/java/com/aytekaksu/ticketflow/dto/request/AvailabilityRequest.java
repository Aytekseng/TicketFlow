package com.aytekaksu.ticketflow.dto.request;

import jakarta.validation.constraints.NotNull;

public record AvailabilityRequest(
    @NotNull(message = "Müsaitlik durumu boş bırakılamaz!")
    Boolean available
) {}
