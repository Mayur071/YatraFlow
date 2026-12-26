
package com.yatraflow.offer.coupon.dto;

import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CouponResponse(

        Long id,

        String code,

        String name,

        String description,

        PromotionDiscountType discountType,

        BigDecimal discountValue,

        BigDecimal maximumDiscountAmount,

        BigDecimal minimumBookingAmount,

        PricingScope scope,

        PricingModule module,

        Long scopeReferenceId,

        Long parentReferenceId,

        PromotionStackingPolicy stackingPolicy,

        LocalDate startDate,

        LocalDate endDate,

        Integer usageLimit,

        Integer usedCount,

        CouponStatus status,

        Long version,

        Instant createdAt,

        Instant updatedAt

) {
}
