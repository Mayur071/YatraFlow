
package com.yatraflow.payment.entity;

import com.yatraflow.payment.enums.PaymentStatus;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "payment_attempts",
        indexes = {
                @Index(
                        name = "idx_payment_attempt_payment_created",
                        columnList = "payment_id, created_at"
                ),
                @Index(
                        name = "idx_payment_attempt_status",
                        columnList = "attempt_status"
                )
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_attempt_provider_reference",
                        columnNames = "provider_reference"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "attempt_status", nullable = false, length = 30)
    @Builder.Default
    private PaymentStatus attemptStatus = PaymentStatus.INITIATED;

    @Column(name = "provider_reference", length = 150)
    private String providerReference;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
