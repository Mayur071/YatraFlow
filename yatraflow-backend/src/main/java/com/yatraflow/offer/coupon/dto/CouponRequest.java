
package com.yatraflow.offer.coupon.dto;

import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponRequest {

    @NotBlank
    @Size(max = 50)
    private String code;

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 500)
    private String description;

    @NotNull
    private PromotionDiscountType discountType;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal discountValue;

    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal maximumDiscountAmount;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal minimumBookingAmount;

    @NotNull
    private PricingScope scope;

    private PricingModule module;

    @NotNull
    private PromotionStackingPolicy stackingPolicy;

    @NotNull
    private LocalDate startDate;

    private LocalDate endDate;

    @NotNull
    @Min(1)
    private Integer usageLimit;

    @NotNull
    private CouponStatus status;


    private Long scopeReferenceId;

    private Long parentReferenceId;
}
