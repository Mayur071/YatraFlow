
package com.yatraflow.offer.coupon.service;

import com.yatraflow.offer.coupon.validation.CouponEligibilityContext;
import com.yatraflow.pricing.enums.PricingModule;

public interface CouponReservationService {

    void reserveCoupon(
            String couponCode,
            PricingModule module,
            String bookingReference,
            CouponEligibilityContext context
    );

    void redeemCoupon(
            PricingModule module,
            String bookingReference
    );

    void releaseCoupon(
            PricingModule module,
            String bookingReference
    );
}
