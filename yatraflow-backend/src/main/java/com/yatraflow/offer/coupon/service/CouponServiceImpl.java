
package com.yatraflow.offer.coupon.service;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.offer.coupon.dto.CouponRequest;
import com.yatraflow.offer.coupon.dto.CouponResponse;
import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.coupon.mapper.CouponMapper;
import com.yatraflow.offer.coupon.repository.CouponRepository;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class CouponServiceImpl implements CouponService {

    private static final BigDecimal MAX_PERCENTAGE =
            new BigDecimal("100");

    private final CouponRepository couponRepository;
    private final CouponMapper couponMapper;

    // CREATE COUPON

    @Override
    public CouponResponse createCoupon(CouponRequest request) {

        validateRequest(request);

        String code = normalizeCode(request.getCode());

        validateUniqueCode(code, null);

        Coupon coupon = couponMapper.toEntity(request);

        coupon.setCode(code);
        coupon.setName(request.getName().trim());
        coupon.setUsedCount(0);
        coupon.setVersion(null);

        try {

            Coupon savedCoupon =
                    couponRepository.saveAndFlush(coupon);

            log.info(
                    "Coupon created. id={}, code={}, scope={}",
                    savedCoupon.getId(),
                    savedCoupon.getCode(),
                    savedCoupon.getScope()
            );

            return couponMapper.toResponse(savedCoupon);

        } catch (DataIntegrityViolationException exception) {

            throw new ResourceAlreadyExistsException(
                    "Coupon code already exists: " + code
            );
        }
    }

    // UPDATE COUPON

    @Override
    public CouponResponse updateCoupon(
            Long couponId,
            CouponRequest request
    ) {

        validateId(couponId);
        validateRequest(request);

        Coupon existingCoupon =
                couponRepository.findById(couponId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Coupon not found with ID: " + couponId
                                )
                        );

        String code = normalizeCode(request.getCode());

        validateUniqueCode(code, couponId);

        if (existingCoupon.getUsedCount() > 0
                && request.getUsageLimit() < existingCoupon.getUsedCount()) {

            throw new BusinessException(
                    "Usage limit cannot be lower than already redeemed count."
            );
        }

        try {

            couponMapper.updateEntity(request, existingCoupon);

            existingCoupon.setCode(code);
            existingCoupon.setName(request.getName().trim());

            // Preserve server-controlled usage count.
            // Mapper must not map usedCount, id, version or audit fields.

            Coupon updatedCoupon =
                    couponRepository.saveAndFlush(existingCoupon);

            log.info(
                    "Coupon updated. id={}, code={}, version={}",
                    updatedCoupon.getId(),
                    updatedCoupon.getCode(),
                    updatedCoupon.getVersion()
            );

            return couponMapper.toResponse(updatedCoupon);

        } catch (OptimisticLockingFailureException exception) {

            throw new BusinessException(
                    "This coupon was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );

        } catch (DataIntegrityViolationException exception) {

            throw new ResourceAlreadyExistsException(
                    "Coupon code already exists: " + code
            );
        }
    }

    // GET COUPON BY ID

    @Override
    @Transactional(readOnly = true)
    public CouponResponse getCouponById(Long couponId) {

        validateId(couponId);

        Coupon coupon =
                couponRepository.findById(couponId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Coupon not found with ID: " + couponId
                                )
                        );

        return couponMapper.toResponse(coupon);
    }

    // GET ALL COUPONS

    @Override
    @Transactional(readOnly = true)
    public Page<CouponResponse> getAllCoupons(Pageable pageable) {

        if (pageable == null) {
            throw new BusinessException(
                    "Pagination is required."
            );
        }

        return couponRepository.findAll(pageable)
                .map(couponMapper::toResponse);
    }

    // ACTIVATE COUPON

    @Override
    public void activateCoupon(Long couponId) {

        validateId(couponId);

        Coupon coupon =
                couponRepository.findById(couponId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Coupon not found with ID: " + couponId
                                )
                        );

        if (coupon.getStatus() == CouponStatus.ACTIVE) {
            throw new BusinessException(
                    "Coupon is already active."
            );
        }

        if (coupon.getEndDate() != null
                && coupon.getEndDate().isBefore(LocalDate.now())) {

            throw new BusinessException(
                    "Expired coupon cannot be activated."
            );
        }

        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BusinessException(
                    "Coupon usage limit has been exhausted."
            );
        }

        try {

            coupon.setStatus(CouponStatus.ACTIVE);
            couponRepository.saveAndFlush(coupon);

            log.info(
                    "Coupon activated. id={}, code={}",
                    coupon.getId(),
                    coupon.getCode()
            );

        } catch (OptimisticLockingFailureException exception) {

            throw new BusinessException(
                    "This coupon was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );
        }
    }

    // DEACTIVATE COUPON

    @Override
    public void deactivateCoupon(Long couponId) {

        validateId(couponId);

        Coupon coupon =
                couponRepository.findById(couponId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Coupon not found with ID: " + couponId
                                )
                        );

        if (coupon.getStatus() == CouponStatus.INACTIVE) {
            throw new BusinessException(
                    "Coupon is already inactive."
            );
        }

        try {

            coupon.setStatus(CouponStatus.INACTIVE);
            couponRepository.saveAndFlush(coupon);

            log.info(
                    "Coupon deactivated. id={}, code={}",
                    coupon.getId(),
                    coupon.getCode()
            );

        } catch (OptimisticLockingFailureException exception) {

            throw new BusinessException(
                    "This coupon was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );
        }
    }

    // REQUEST VALIDATION

    private void validateRequest(CouponRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Coupon request cannot be null."
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException("Coupon name is required.");
        }

        if (request.getDiscountType() == null) {
            throw new BusinessException("Discount type is required.");
        }

        if (request.getDiscountValue() == null
                || request.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {

            throw new BusinessException(
                    "Discount value must be greater than zero."
            );
        }

        if (request.getDiscountType() == PromotionDiscountType.PERCENTAGE
                && request.getDiscountValue().compareTo(MAX_PERCENTAGE) > 0) {

            throw new BusinessException(
                    "Percentage discount cannot exceed 100%."
            );
        }

        if (request.getMaximumDiscountAmount() != null) {

            if (request.getDiscountType() != PromotionDiscountType.PERCENTAGE) {
                throw new BusinessException(
                        "Maximum discount cap is only applicable to percentage coupons."
                );
            }

            if (request.getMaximumDiscountAmount()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessException(
                        "Maximum discount amount must be greater than zero."
                );
            }
        }

        if (request.getMinimumBookingAmount() == null
                || request.getMinimumBookingAmount()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new BusinessException(
                    "Minimum booking amount cannot be negative."
            );
        }

        if (request.getScope() == null) {
            throw new BusinessException("Coupon scope is required.");
        }

        if (request.getStackingPolicy() == null) {
            throw new BusinessException(
                    "Coupon stacking policy is required."
            );
        }

        if (request.getStartDate() == null) {
            throw new BusinessException(
                    "Coupon start date is required."
            );
        }

        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Coupon start date cannot be in the past."
            );
        }

        if (request.getEndDate() != null
                && request.getEndDate().isBefore(request.getStartDate())) {

            throw new BusinessException(
                    "Coupon end date cannot be before start date."
            );
        }

        if (request.getUsageLimit() == null
                || request.getUsageLimit() <= 0) {

            throw new BusinessException(
                    "Coupon usage limit must be greater than zero."
            );
        }

        if (request.getStatus() == null) {
            throw new BusinessException(
                    "Coupon status is required."
            );
        }

        validateScopeConfiguration(request);
    }

    // SCOPE VALIDATION

    private void validateScopeConfiguration(CouponRequest request) {

        PricingScope scope = request.getScope();
        PricingModule module = request.getModule();

        Long parentReferenceId = request.getParentReferenceId();
        Long scopeReferenceId = request.getScopeReferenceId();

        switch (scope) {

            case GLOBAL -> {

                if (module != null
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "GLOBAL scope cannot contain module or reference IDs."
                    );
                }
            }

            case MODULE -> {

                if (module == null
                        || !isSupportedModule(module)
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "MODULE scope requires HOTEL, FLIGHT or TRAIN module "
                                    + "and no reference IDs."
                    );
                }
            }

            case HOTEL -> validateTargetedScope(
                    module, PricingModule.HOTEL,
                    parentReferenceId, scopeReferenceId, scope
            );

            case ROOM_TYPE -> validateTargetedScope(
                    module, PricingModule.HOTEL,
                    parentReferenceId, scopeReferenceId, scope
            );

            case FLIGHT_ROUTE, FLIGHT_CLASS -> validateTargetedScope(
                    module, PricingModule.FLIGHT,
                    parentReferenceId, scopeReferenceId, scope
            );

            case TRAIN_ROUTE, TRAIN_CLASS, TRAIN_QUOTA -> validateTargetedScope(
                    module, PricingModule.TRAIN,
                    parentReferenceId, scopeReferenceId, scope
            );

            default -> throw new BusinessException(
                    "Unsupported coupon scope: " + scope
            );
        }
    }

    private void validateTargetedScope(
            PricingModule actualModule,
            PricingModule expectedModule,
            Long parentReferenceId,
            Long scopeReferenceId,
            PricingScope scope
    ) {

        if (actualModule != expectedModule || scopeReferenceId == null) {
            throw new BusinessException(
                    "Invalid module or reference configuration for scope: " + scope
            );
        }

        if (scopeReferenceId <= 0
                || (parentReferenceId != null && parentReferenceId <= 0)) {

            throw new BusinessException(
                    "Reference IDs must be positive."
            );
        }

        if ((scope == PricingScope.HOTEL
                || scope == PricingScope.FLIGHT_ROUTE
                || scope == PricingScope.TRAIN_ROUTE)
                && parentReferenceId != null) {

            throw new BusinessException(
                    "Parent reference ID is not allowed for scope: " + scope
            );
        }

        if ((scope == PricingScope.ROOM_TYPE
                || scope == PricingScope.FLIGHT_CLASS
                || scope == PricingScope.TRAIN_CLASS
                || scope == PricingScope.TRAIN_QUOTA)
                && parentReferenceId == null) {

            throw new BusinessException(
                    "Parent reference ID is required for scope: " + scope
            );
        }
    }

    // UNIQUE CODE VALIDATION

    private void validateUniqueCode(String code, Long excludeId) {

        couponRepository.findByCodeIgnoreCase(code)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(excludeId)) {
                        throw new ResourceAlreadyExistsException(
                                "Coupon code already exists: " + code
                        );
                    }
                });
    }

    private String normalizeCode(String code) {

        if (code == null || code.isBlank()) {
            throw new BusinessException(
                    "Coupon code is required."
            );
        }

        return code.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isSupportedModule(PricingModule module) {

        return module == PricingModule.HOTEL
                || module == PricingModule.FLIGHT
                || module == PricingModule.TRAIN;
    }

    private void validateId(Long couponId) {

        if (couponId == null || couponId <= 0) {
            throw new BusinessException(
                    "Invalid coupon ID."
            );
        }
    }
}
