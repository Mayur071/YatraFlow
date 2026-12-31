package com.yatraflow.payment.entity;

import com.yatraflow.customer.hotel.booking.enums.PaymentStatus;
import com.yatraflow.payment.enums.PaymentMethod;
import com.yatraflow.payment.enums.PaymentPurpose;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.user.entity.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_idempotency_key",
                        columnNames = "idempotency_key"
                ),
                @UniqueConstraint(
                        name = "uk_payment_provider_reference",
                        columnNames =  "provider_reference"

                )
        },

        indexes = {
                @Index(
                        name = "idx_payment_user_created",
                        columnList = "user_id, created_at"
                ),
                @Index(
                        name = "idx_payment_booking",
                        columnList = "module, booking_reference"
                ),
                @Index(
                        name = "idx_payment_status_created",
                        columnList = "payment_status, created_at"
                )
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;


    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PricingModule module;

    @NotBlank
    @Column(name = "booking_reference", nullable = false, length = 50)
    private String bookingReference;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_purpose", nullable = false, length = 30)
    private PaymentPurpose purpose;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 12, fraction = 2)
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotBlank
    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.INITIATED;

    @Column(name = "provider_reference", length = 150)
    private String providerReference;

    @NotBlank
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
