package com.aytekaksu.ticketflow.dto.response;

import com.aytekaksu.ticketflow.entity.Product;

import java.time.LocalDateTime;

public record ProductResponse (
    Long id,
    String name,
    String serialNumber,
    String productType,
    LocalDateTime purchaseDate,
    LocalDateTime warrantyEndDate,
    boolean outOfWarranty,
    Product.Status status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long ownerId
){}
