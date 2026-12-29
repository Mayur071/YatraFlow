package com.yatraflow.customer.hotel.booking.validation;

import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.validation.CouponEligibilityContext;
import com.yatraflow.offer.coupon.validation.CouponEligibilityValidator;
import com.yatraflow.offer.coupon.validation.CouponScopeValidator;
import com.yatraflow.pricing.enums.PricingModule;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HotelCouponEligibilityValidator
        implements CouponEligibilityValidator {

    private final CouponScopeValidator scopeValidator;

    @Override
    public PricingModule getSupportedModule() {
        return PricingModule.HOTEL;
    }

    @Override
    public void validate(
            Coupon coupon,
            CouponEligibilityContext context
    ) {
        scopeValidator.validate(
                coupon,
                PricingModule.HOTEL,
                context
        );
    }
}