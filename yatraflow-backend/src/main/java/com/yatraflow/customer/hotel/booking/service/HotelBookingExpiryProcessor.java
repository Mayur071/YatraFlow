
package com.yatraflow.customer.hotel.booking.service;

import com.yatraflow.customer.hotel.booking.entity.HotelBooking;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.enums.PaymentStatus;
import com.yatraflow.customer.hotel.booking.repository.HotelBookingRepository;

import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.offer.coupon.service.CouponReservationService;
import com.yatraflow.pricing.enums.PricingModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelBookingExpiryProcessor {

    private final HotelBookingRepository bookingRepository;

    private final HotelInventoryReservationService inventoryReservationService;

    private final CouponReservationService couponReservationService;


    @Transactional
    public boolean expireBooking(String bookingReference) {

        /*
         * Lock booking row first.
         * Concurrent cancellation or payment processing must wait.
         */
        HotelBooking booking = bookingRepository
                .findByBookingReferenceWithLock(bookingReference)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found during expiry processing."
                        )
                );

        Instant now = Instant.now();

        /*
         * Recheck the state after acquiring the lock.
         * Another transaction may already have cancelled,
         * confirmed or expired this booking.
         */
        if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) {
            log.debug(
                    "Booking expiry skipped due to changed status. reference={}, status={}",
                    bookingReference,
                    booking.getBookingStatus()
            );

            return false;
        }

        if (booking.getPaymentStatus() != PaymentStatus.PENDING) {

            log.warn(
                    "Booking expiry skipped because payment is not pending. reference={}, paymentStatus={}",
                    bookingReference,
                    booking.getPaymentStatus()
            );

            return false;
        }

        if (booking.getHoldExpiresAt() == null
                || booking.getHoldExpiresAt().isAfter(now)) {

            log.debug(
                    "Booking expiry skipped because hold is not expired. reference={}",
                    bookingReference
            );

            return false;
        }

        /*
         * Release reserved inventory.
         * This participates in the same transaction.
         */
        inventoryReservationService.releaseReservedRooms(
                booking.getRoomType().getId(),
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getRooms()
        );

        // Release coupon reservation if present.
        couponReservationService.releaseCoupon(
                PricingModule.HOTEL,
                booking.getBookingReference()
        );


        booking.setBookingStatus(BookingStatus.EXPIRED);
        booking.setHoldExpiresAt(null);

        /*
         * Managed entity is updated by JPA dirty checking.
         */
        log.info(
                "Hotel booking expired and inventory released. reference={}, roomTypeId={}, rooms={}",
                bookingReference,
                booking.getRoomType().getId(),
                booking.getRooms()
        );

        return true;
    }
}
