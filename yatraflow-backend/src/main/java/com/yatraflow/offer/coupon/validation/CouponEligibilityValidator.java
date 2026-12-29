package com.yatraflow.offer.coupon.validation;

import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.pricing.enums.PricingModule;

public interface CouponEligibilityValidator {

    PricingModule getSupportedModule();

    void validate(Coupon coupon,  CouponEligibilityContext context);
}
