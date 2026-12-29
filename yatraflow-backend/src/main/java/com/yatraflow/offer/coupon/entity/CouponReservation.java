
package com.yatraflow.offer.coupon.entity;

import com.yatraflow.offer.coupon.enums.CouponReservationStatus;
import com.yatraflow.pricing.enums.PricingModule;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "coupon_reservations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_coupon_reservation_module_booking",
                        columnNames = {"module", "booking_reference"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_coupon_reservation_coupon_status",
                        columnList = "coupon_id, status"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PricingModule module;

    @NotBlank
    @Column(name = "booking_reference", nullable = false, length = 50)
    private String bookingReference;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private CouponReservationStatus status =
            CouponReservationStatus.RESERVED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant redeemedAt;

    private Instant releasedAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
