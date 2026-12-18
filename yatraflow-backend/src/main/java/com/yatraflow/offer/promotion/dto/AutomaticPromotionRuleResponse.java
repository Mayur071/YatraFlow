
package com.yatraflow.offer.promotion.dto;

import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AutomaticPromotionRuleResponse(

        Long id,

        String name,

        String promotionCode,

        PromotionDiscountType discountType,

        BigDecimal discountValue,

        BigDecimal maximumDiscountAmount,

        BigDecimal minimumBookingAmount,

        PricingScope scope,

        PricingModule module,

        Long parentReferenceId,

        Long scopeReferenceId,

        PromotionStackingPolicy stackingPolicy,

        LocalDate effectiveFrom,

        LocalDate effectiveTo,

        Boolean active,

        Integer priority,

        Long version,

        Instant createdAt,

        Instant updatedAt
) {
}
