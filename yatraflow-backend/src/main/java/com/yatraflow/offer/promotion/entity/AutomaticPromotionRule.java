
package com.yatraflow.offer.promotion.entity;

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
        name = "automatic_promotion_rules",
        indexes = {

                @Index(
                        name = "idx_promotion_scope_module",
                        columnList = "scope, module"
                ),

                @Index(
                        name = "idx_promotion_parent_reference",
                        columnList = "parent_reference_id"
                ),

                @Index(
                        name = "idx_promotion_scope_reference",
                        columnList = "scope_reference_id"
                ),

                @Index(
                        name = "idx_promotion_active_dates",
                        columnList = "active, effective_from, effective_to"
                ),

                @Index(
                        name = "idx_promotion_code",
                        columnList = "promotion_code"
                )


        }

        


)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AutomaticPromotionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(max = 50)
    @Column(name = "promotion_code", nullable = false, length = 50)
    private String promotionCode;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private PromotionDiscountType discountType;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    /*
     * Optional maximum discount cap.
     * Primarily useful for percentage promotions.
     */
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "maximum_discount_amount", precision = 12, scale = 2)
    private BigDecimal maximumDiscountAmount;

    /*
     * Promotion applies only when booking amount
     * is strictly greater than this threshold.
     */
    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    @Column(name = "minimum_booking_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumBookingAmount;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PricingScope scope;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PricingModule module;

    @Column(name = "parent_reference_id")
    private Long parentReferenceId;

    @Column(name = "scope_reference_id")
    private Long scopeReferenceId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "stacking_policy", nullable = false, length = 20)
    private PromotionStackingPolicy stackingPolicy;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @NotNull
    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @NotNull
    @Builder.Default
    @Column(nullable = false)
    private Integer priority = 0;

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
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }
}
