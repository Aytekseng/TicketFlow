package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.request.SyncUserRequest;
import com.aytekaksu.ticketflow.dto.response.UserResponse;
import com.aytekaksu.ticketflow.entity.User;

import java.util.List;

public interface UserService {
    List<UserResponse> getAllUsers();
    UserResponse getUserById(Long id);
    UserResponse getUserByKeycloakId(String keycloakId);
    UserResponse syncUserFromKeycloak(SyncUserRequest request);
    User getCurrentUser();
    /** Lets the current agent mark themselves as available or unavailable. */
    UserResponse updateMyAvailability(boolean available);
}
