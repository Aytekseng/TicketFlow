package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByKeycloakId(String keycloakId);
    Optional<User> findByUsername(String username);
    List<User> findByRoleOrderByFullNameAsc(User.Role role);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
