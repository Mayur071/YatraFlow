package com.yatraflow.offer.coupon.validation;

import java.math.BigDecimal;

public record CouponEligibilityContext(
        Long referenceId,
        Long parentReferenceId,
        BigDecimal grossAmount
) {
}
