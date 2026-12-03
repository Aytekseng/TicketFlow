package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.request.AvailabilityRequest;
import com.aytekaksu.ticketflow.dto.request.SyncUserRequest;
import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.UserResponse;
import com.aytekaksu.ticketflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Log4j2
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    @PreAuthorize("hasAnyRole('ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(){
        return ResponseEntity.ok(ApiResponse.success(userService.getAllUsers(), "Kullanıcılar başarıyla listelendi."));
    }

    @PreAuthorize("hasAnyRole('ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByKeycloakId(@PathVariable String id){
        if(id == null || id.isBlank())
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        return ResponseEntity.ok(ApiResponse.success(userService.getUserByKeycloakId(id), "Kullanıcı başarıyla getirildi. KeycloakID: " + id));
    }

    @PreAuthorize("hasRole('ITSM_AGENT')")
    @PutMapping("/me/availability")
    public ResponseEntity<ApiResponse<UserResponse>> updateMyAvailability(@Valid @RequestBody AvailabilityRequest request){
        return ResponseEntity.ok(ApiResponse.success(userService.updateMyAvailability(request.available()), "Müsaitlik durumu güncellendi."));
    }

    @PreAuthorize("hasAnyRole('ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT', 'ITSM_USER')")
    @PostMapping("/sync")
    public ResponseEntity<ApiResponse<UserResponse>> syncFromKeycloak(@Valid @RequestBody SyncUserRequest request){
        log.info("React'ten sync isteği geldi. E-posta: {}", request.email());
        return ResponseEntity.ok(ApiResponse.success(userService.syncUserFromKeycloak(request), "Kullanıcı başarıyla senkronize edildi."));
    }

}
