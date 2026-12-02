package com.aytekaksu.ticketflow.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.aytekaksu.ticketflow.entity.User.Role;

public record SyncUserRequest (
    @NotBlank(message = "Kullanıcı adı boş bırakılamaz!")
    String username,

    @NotBlank(message = "Ad ve Soyad boş bırakılamaz!")
    String fullName,

    @NotBlank(message = "E-mail boş bırakılamaz!")
    @Email(message = "Geçerli bir e-posta adresi giriniz!")
    String email,

    @NotNull(message = "Kullanıcı rolü seçilmelidir!")
    Role role,

    @NotBlank(message = "Keycloak ID boş bırakılamaz!")
    String keycloakId
) {}