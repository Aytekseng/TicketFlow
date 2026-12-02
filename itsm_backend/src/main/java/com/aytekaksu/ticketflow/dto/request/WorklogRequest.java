package com.aytekaksu.ticketflow.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record WorklogRequest (
    @NotNull(message = "Harcanan süre boş bırakılamaz!")
    @Min(value = 1, message = "Harcanan süre en az 1 dakika olmalıdır!")
    Long timeSpent,
    @NotBlank(message = "Yapılan işlem açıklaması boş bırakılamaz!")
    String description
) {}
