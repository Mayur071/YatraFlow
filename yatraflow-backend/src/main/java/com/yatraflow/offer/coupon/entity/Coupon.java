package com.yatraflow.offer.coupon.entity;

import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "coupons",
        indexes = {
                @Index(
                        name = "idx_coupon_code",
                        columnList = "code"
                ),
                @Index(
                        name = "idx_coupon_scope_module",
                        columnList = "scope, module"
                ),
                @Index(
                        name = "idx_coupon_status_dates",
                        columnList = "status, start_date, end_date"
                )
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_coupon_code",
                        columnNames = "code"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, length = 50, unique = true)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String name;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private PromotionDiscountType discountType;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "maximum_discount_amount", precision = 12, scale = 2)
    private BigDecimal maximumDiscountAmount;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    @Column(name = "minimum_booking_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumBookingAmount;


    @Column(name = "scope_reference_id")
    private Long scopeReferenceId;

    @Column(name = "parent_reference_id")
    private Long parentReferenceId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PricingScope scope;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PricingModule module;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "stacking_policy", nullable = false, length = 20)
    private PromotionStackingPolicy stackingPolicy;

    @NotNull
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @NotNull
    @Min(1)
    @Column(name = "usage_limit", nullable = false)
    private Integer usageLimit;

    @NotNull
    @Builder.Default
    @Min(0)
    @Column(name = "used_count", nullable = false)
    private Integer usedCount = 0;

    @NotNull
    @Builder.Default
    @Min(0)
    @Column(name = "reserved_count", nullable = false)
    private Integer reservedCount = 0;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false, length = 20)
    private CouponStatus status = CouponStatus.ACTIVE;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;

        if (this.usedCount == null) {
            this.usedCount = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}