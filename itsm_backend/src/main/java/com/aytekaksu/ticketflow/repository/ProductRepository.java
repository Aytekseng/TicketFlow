package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySerialNumber(String serialNumber);
    boolean existsBySerialNumber(String serialNumber);
    List<Product> findAllByOwnerId(Long ownerId);
}
