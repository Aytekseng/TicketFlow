package com.aytekaksu.ticketflow.dto.response;

import com.aytekaksu.ticketflow.entity.User.Role;

public record UserResponse (
    Long id,
    String keycloakId,
    String username,
    String fullName,
    String email,
    Role role,
    boolean available
) {}
