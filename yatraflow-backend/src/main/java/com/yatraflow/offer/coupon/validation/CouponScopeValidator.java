
package com.yatraflow.offer.coupon.validation;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import org.springframework.stereotype.Component;

@Component
public class CouponScopeValidator {

    public void validate(
            Coupon coupon,
            PricingModule module,
            CouponEligibilityContext context
    ) {

        if (coupon.getScope() == null || module == null) {
            throw new BusinessException(
                    "Coupon scope or module is invalid."
            );
        }

        boolean eligible = switch (coupon.getScope()) {

            case GLOBAL -> true;

            case MODULE ->
                    coupon.getModule() == module;

            case HOTEL ->
                    module == PricingModule.HOTEL
                            && coupon.getModule() == module
                            && context.parentReferenceId() != null
                            && context.parentReferenceId()
                            .equals(coupon.getScopeReferenceId());

            case ROOM_TYPE ->
                    module == PricingModule.HOTEL
                            && coupon.getModule() == module
                            && context.parentReferenceId() != null
                            && context.referenceId() != null
                            && context.parentReferenceId()
                            .equals(coupon.getParentReferenceId())
                            && context.referenceId()
                            .equals(coupon.getScopeReferenceId());

            default ->
                    module == coupon.getModule()
                            && context.referenceId() != null
                            && context.referenceId()
                            .equals(coupon.getScopeReferenceId())
                            && (coupon.getParentReferenceId() == null
                            || coupon.getParentReferenceId()
                            .equals(context.parentReferenceId()));
        };

        if (!eligible) {
            throw new BusinessException(
                    "Coupon is not applicable to this booking."
            );
        }
    }
}
