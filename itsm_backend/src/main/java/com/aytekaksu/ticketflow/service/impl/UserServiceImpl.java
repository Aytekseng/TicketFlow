package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.SyncUserRequest;
import com.aytekaksu.ticketflow.dto.response.UserResponse;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ErrorCode;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.UserMapper;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Log4j2
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(userMapper::toResponse).toList();
    }

    @Override
    public UserResponse getUserById(Long id) {
        if(id == null || id == 0)
            throw new ValidationException("ID boş olamaz!");
        return userRepository.findById(id).map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı! ID: " + id));
    }

    @Override
    public UserResponse getUserByKeycloakId(String keycloakId) {
        if(keycloakId == null || keycloakId.isBlank())
            throw new ValidationException("KeycloakID boş olamaz!");
        return userRepository.findByKeycloakId(keycloakId).map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı! KeycloakID: " + keycloakId));
    }

    @Override
    @Transactional
    public UserResponse syncUserFromKeycloak(SyncUserRequest request) {
        if(request == null)
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt))
            throw new ValidationException("Yetkilendirme tipi desteklenmiyor veya token geçersiz!");

        // Identity always comes from the signed JWT, never from the request body.
        // Body values are only used as a fallback when the token lacks a profile claim.
        String keycloakId = jwt.getSubject();
        String username = firstNonBlank(jwt.getClaimAsString("preferred_username"), request.username());
        String fullName = firstNonBlank(jwt.getClaimAsString("name"), request.fullName());
        String email = firstNonBlank(jwt.getClaimAsString("email"), request.email());

        if(request.keycloakId() != null && !request.keycloakId().equals(keycloakId))
            log.warn("Sync request body keycloakId does not match token subject; body value ignored. Token sub: {}", keycloakId);

        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        List<String> keycloakRoles = realmAccess != null ? (List<String>) realmAccess.get("roles") : null;

        String safeRole = "ITSM_USER";
        if(keycloakRoles != null){
            if(keycloakRoles.contains("ITSM_ADMIN")) safeRole = "ITSM_ADMIN";
            else if(keycloakRoles.contains("ITSM_MANAGER")) safeRole = "ITSM_MANAGER";
            else if(keycloakRoles.contains("ITSM_AGENT")) safeRole = "ITSM_AGENT";
        }

        Optional<User> existingUserOpt = userRepository.findByKeycloakId(keycloakId);

        if(existingUserOpt.isPresent()) {
            log.info("Mevcut kullanıcı sisteme giriş yaptı. KeycloakID: {}", keycloakId);
            User existingUser = existingUserOpt.get();
            boolean needsUpdate = false;

            if(!(Objects.equals(existingUser.getFullName(),fullName))){
                existingUser.setFullName(fullName);
                needsUpdate = true;
            }
            if(!(Objects.equals(existingUser.getEmail(),email))){
                existingUser.setEmail(email);
                needsUpdate = true;
            }
            if(!(Objects.equals(existingUser.getRole().name(), safeRole))){
                existingUser.setRole(User.Role.valueOf(safeRole));
                needsUpdate = true;
            }

            if(needsUpdate)
            {
                log.info("Keycloak verilerinde değişiklik tespit edildi. 'Shadow user' güncelleniyor. KeycloakID: {}", keycloakId);
                existingUser = userRepository.save(existingUser);
            }

            return userMapper.toResponse(existingUser);
        }

        log.info("Yeni kullanıcı tespit edildi, Veritabanına 'shadow user' olarak ekleniyor. KeycloakID: {}", keycloakId);

        User newUser = User.builder()
                .keycloakId(keycloakId)
                .username(username)
                .fullName(fullName)
                .email(email)
                .role(User.Role.valueOf(safeRole))
                .build();

        return userMapper.toResponse(userRepository.save(newUser));
    }

    @Override
    @Transactional
    public UserResponse updateMyAvailability(boolean available) {
        User currentUser = getCurrentUser();
        currentUser.setAvailable(available);
        log.info("Agent availability changed. User ID: {}, Available: {}", currentUser.getId(), available);
        return userMapper.toResponse(userRepository.save(currentUser));
    }

    private static String firstNonBlank(String primary, String fallback){
        return (primary != null && !primary.isBlank()) ? primary : fallback;
    }

    @Override
    public User getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication == null || !authentication.isAuthenticated()){
            throw new ValidationException("Güvenlik bağlamında aktif bir oturum bulunamadı!");
        }

        Object principal = authentication.getPrincipal();
        if(!(principal instanceof Jwt jwt)){
            throw new ValidationException("Yetkilendirme tipi desteklenmiyor veya token geçersiz!");
        }

        String keycloakId = jwt.getSubject();

        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException(("Giriş yapan kullanıcı yerel veritabanında (Shadow User) bulunamadı! Keycloak ID: " + keycloakId)));
    }
}
