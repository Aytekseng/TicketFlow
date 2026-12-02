package com.aytekaksu.ticketflow.dto.request;

import com.aytekaksu.ticketflow.entity.Product;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ProductRequest(
    @NotBlank(message = "Name can not be null!")
    String name,
    @NotBlank(message = "Serial number can not be null!")
    String serialNumber,
    @NotBlank(message = "Product type can not be null!")
    String productType,
    @NotNull(message = "Purchase date can not be null!")
    LocalDateTime purchaseDate,
    @NotNull(message = "Warranty end date can not be null!")
    LocalDateTime warrantyEndDate,
    @NotNull(message = "Status can not be null!")
    Product.Status status,
    Long ownerId
){}
