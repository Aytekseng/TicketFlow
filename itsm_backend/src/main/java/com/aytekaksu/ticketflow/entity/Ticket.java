package com.aytekaksu.ticketflow.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uuid", unique = true, nullable = false, updatable = false)
    private String uuid;

    @Column(nullable = false, length = 150)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "sla_target_date",nullable = false)
    private LocalDateTime slaTargetDate;

    /** Set when the ticket moves to RESOLVED; null for tickets resolved before V5. */
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    /** When the SLA breach e-mail was sent; reset when the SLA target is recalculated. */
    @Column(name = "sla_breach_notified_at")
    private LocalDateTime slaBreachNotifiedAt;

    @Column(name = "created_at",updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID().toString();
        }
    }

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by",nullable = false)
    private User createdBy;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = true)
    private Product product;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Comment> comments;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Worklog> worklogs;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Attachment> attachments;

    /** CLOSED and CANCELLED tickets accept no further changes. */
    public boolean isFinalStatus() {
        return status == Status.CLOSED || status == Status.CANCELLED;
    }

    /**
     * True when the ticket missed its SLA target: resolved after the target, or still open past it.
     * Cancelled tickets and tickets resolved before resolution times were recorded never count.
     */
    public boolean isSlaBreached() {
        if (slaTargetDate == null || status == Status.CANCELLED)
            return false;
        if (resolvedAt != null)
            return resolvedAt.isAfter(slaTargetDate);
        if (status == Status.RESOLVED || status == Status.CLOSED)
            return false;
        return LocalDateTime.now().isAfter(slaTargetDate);
    }

    public enum Priority{ LOW,MEDIUM,HIGH }
    public enum Status{ NEW, IN_PROGRESS, WAITING_FOR_CUSTOMER, RESOLVED, CLOSED, CANCELLED }
}
