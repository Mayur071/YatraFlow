
package com.yatraflow.offer.promotion.dto;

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
public class AutomaticPromotionRuleRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 50)
    private String promotionCode;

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

    @Positive
    private Long parentReferenceId;

    @Positive
    private Long scopeReferenceId;

    @NotNull
    private PromotionStackingPolicy stackingPolicy;

    @NotNull
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotNull
    private Boolean active;

    @NotNull
    private Integer priority;
}
