package com.aytekaksu.ticketflow.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Table(name = "products")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 35)
    private String name;

    @Column(name = "serial_number",nullable = false, length = 50, unique = true)
    private String serialNumber;

    @Column(name = "purchase_date", nullable = false)
    private LocalDateTime purchaseDate;

    @Column(name = "warranty_end_date", nullable = false)
    private LocalDateTime warrantyEndDate;

    @Column(name = "product_type",length = 35 , nullable = false)
    private String productType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "created_at",updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "product",fetch = FetchType.LAZY)
    private List<Ticket> tickets;

    /** True once the warranty end date has passed. */
    public boolean isOutOfWarranty() {
        return warrantyEndDate != null && warrantyEndDate.isBefore(LocalDateTime.now());
    }

    public enum Status{ ACTIVE, FAULTY, IN_STORAGE }
}
