package com.yatraflow.offer.coupon.service;

import com.yatraflow.offer.coupon.dto.CouponRequest;
import com.yatraflow.offer.coupon.dto.CouponResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CouponService {

    CouponResponse createCoupon(CouponRequest request);

    CouponResponse updateCoupon(Long couponId, CouponRequest request);

    CouponResponse getCouponById(Long couponId);

    Page<CouponResponse> getAllCoupons(Pageable pageable);

    void activateCoupon(Long couponId);

    void deactivateCoupon(Long couponId);
}
