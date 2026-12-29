
package com.yatraflow.offer.coupon.service;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.entity.CouponReservation;
import com.yatraflow.offer.coupon.enums.CouponReservationStatus;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.coupon.repository.CouponRepository;
import com.yatraflow.offer.coupon.repository.CouponReservationRepository;
import com.yatraflow.offer.coupon.validation.CouponEligibilityContext;
import com.yatraflow.offer.coupon.validation.CouponEligibilityValidator;

import com.yatraflow.pricing.enums.PricingModule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CouponReservationServiceImpl
        implements CouponReservationService {

    private final CouponRepository couponRepository;
    private final CouponReservationRepository reservationRepository;

    private final List<CouponEligibilityValidator> eligibilityValidators;

    private final Map<PricingModule, CouponEligibilityValidator> validatorMap;

    public CouponReservationServiceImpl(
            CouponRepository couponRepository,
            CouponReservationRepository reservationRepository,
            List<CouponEligibilityValidator> eligibilityValidators
    ) {
        this.couponRepository = couponRepository;
        this.reservationRepository = reservationRepository;
        this.eligibilityValidators = List.copyOf(eligibilityValidators);

        EnumMap<PricingModule, CouponEligibilityValidator> validators =
                new EnumMap<>(PricingModule.class);

        for (CouponEligibilityValidator validator : eligibilityValidators) {

            CouponEligibilityValidator previous = validators.putIfAbsent(
                    validator.getSupportedModule(),
                    validator
            );

            if (previous != null) {
                throw new IllegalStateException(
                        "Duplicate coupon eligibility validator for module: "
                                + validator.getSupportedModule()
                );
            }
        }

        this.validatorMap = Collections.unmodifiableMap(validators);
    }

    @Override
    @Transactional
    public void reserveCoupon(
            String couponCode,
            PricingModule module,
            String bookingReference,
            CouponEligibilityContext context
    ) {

        validateReservationRequest(
                couponCode,
                module,
                bookingReference,
                context
        );

        Coupon coupon = couponRepository
                .findByCodeWithLock(couponCode.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Coupon is no longer available."
                        )
                );

        LocalDate today = LocalDate.now();

        validateCouponAvailability(coupon, today);

        CouponEligibilityValidator validator = validatorMap.get(module);

        if (validator == null) {
            throw new BusinessException(
                    "Coupon validation is not supported for this module."
            );
        }

        validator.validate(coupon, context);

        if (context.grossAmount() == null
                || coupon.getMinimumBookingAmount() == null
                || context.grossAmount().compareTo(
                coupon.getMinimumBookingAmount()
        ) < 0) {

            throw new BusinessException(
                    "Minimum booking amount requirement is not met."
            );
        }

        if (reservationRepository.existsByModuleAndBookingReference(
                module,
                bookingReference
        )) {
            throw new BusinessException(
                    "Coupon reservation already exists for this booking."
            );
        }

        int reserved = couponRepository.reserveUsageIfAvailable(
                coupon.getId(),
                CouponStatus.ACTIVE,
                today
        );

        if (reserved != 1) {
            throw new BusinessException(
                    "Coupon usage limit has been reached."
            );
        }

        CouponReservation reservation = CouponReservation.builder()
                .coupon(coupon)
                .module(module)
                .bookingReference(bookingReference)
                .status(CouponReservationStatus.RESERVED)
                .build();

        reservationRepository.save(reservation);

        log.info(
                "Coupon reserved. couponId={}, module={}, bookingReference={}",
                coupon.getId(),
                module,
                bookingReference
        );
    }

    @Override
    @Transactional
    public void redeemCoupon(
            PricingModule module,
            String bookingReference
    ) {

        CouponReservation reservation =
                getLockedReservation(module, bookingReference);

        if (reservation.getStatus() == CouponReservationStatus.REDEEMED) {
            log.debug(
                    "Coupon already redeemed. module={}, bookingReference={}",
                    module,
                    bookingReference
            );
            return;
        }

        if (reservation.getStatus() != CouponReservationStatus.RESERVED) {
            throw new BusinessException(
                    "Coupon reservation is no longer redeemable."
            );
        }

        int updated = couponRepository.redeemReservedUsage(
                reservation.getCoupon().getId()
        );

        if (updated != 1) {
            throw new BusinessException(
                    "Unable to redeem reserved coupon usage."
            );
        }

        reservation.setStatus(CouponReservationStatus.REDEEMED);
        reservation.setRedeemedAt(Instant.now());

        log.info(
                "Coupon redeemed. module={}, bookingReference={}, couponId={}",
                module,
                bookingReference,
                reservation.getCoupon().getId()
        );
    }

    @Override
    @Transactional
    public void releaseCoupon(
            PricingModule module,
            String bookingReference
    ) {

        validateBookingReference(module, bookingReference);

        CouponReservation reservation = reservationRepository
                .findByModuleAndBookingReferenceWithLock(
                        module,
                        bookingReference
                )
                .orElse(null);

        if (reservation == null) {
            log.debug(
                    "No coupon reservation found. module={}, bookingReference={}",
                    module,
                    bookingReference
            );
            return;
        }

        if (reservation.getStatus() == CouponReservationStatus.RELEASED
                || reservation.getStatus() == CouponReservationStatus.REDEEMED) {

            log.debug(
                    "Coupon release skipped. module={}, bookingReference={}, status={}",
                    module,
                    bookingReference,
                    reservation.getStatus()
            );
            return;
        }

        int updated = couponRepository.releaseReservedUsage(
                reservation.getCoupon().getId()
        );

        if (updated != 1) {
            throw new BusinessException(
                    "Unable to release reserved coupon usage."
            );
        }

        reservation.setStatus(CouponReservationStatus.RELEASED);
        reservation.setReleasedAt(Instant.now());

        log.info(
                "Coupon reservation released. module={}, bookingReference={}",
                module,
                bookingReference
        );
    }

    private CouponReservation getLockedReservation(
            PricingModule module,
            String bookingReference
    ) {

        validateBookingReference(module, bookingReference);

        return reservationRepository
                .findByModuleAndBookingReferenceWithLock(
                        module,
                        bookingReference
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Coupon reservation not found."
                        )
                );
    }

    private void validateReservationRequest(
            String couponCode,
            PricingModule module,
            String bookingReference,
            CouponEligibilityContext context
    ) {

        if (couponCode == null || couponCode.isBlank()) {
            throw new BusinessException("Coupon code is required.");
        }

        validateBookingReference(module, bookingReference);

        if (context == null) {
            throw new BusinessException(
                    "Coupon eligibility context is required."
            );
        }

        if (context.grossAmount() == null
                || context.grossAmount().signum() < 0) {
            throw new BusinessException(
                    "Invalid booking amount for coupon validation."
            );
        }
    }

    private void validateBookingReference(
            PricingModule module,
            String bookingReference
    ) {

        if (module == null || bookingReference == null
                || bookingReference.isBlank()) {

            throw new BusinessException(
                    "Valid module and booking reference are required."
            );
        }
    }

    private void validateCouponAvailability(
            Coupon coupon,
            LocalDate today
    ) {

        if (coupon.getStatus() != CouponStatus.ACTIVE
                || coupon.getStartDate() == null
                || coupon.getStartDate().isAfter(today)
                || (coupon.getEndDate() != null
                && coupon.getEndDate().isBefore(today))) {

            throw new BusinessException(
                    "Coupon is no longer active."
            );
        }
    }
}
