package com.yatraflow.payment.service.impl;

import com.yatraflow.customer.hotel.booking.entity.HotelBooking;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.repository.HotelBookingRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.offer.coupon.entity.CouponReservation;
import com.yatraflow.offer.coupon.service.CouponReservationService;
import com.yatraflow.payment.entity.Payment;
import com.yatraflow.payment.entity.PaymentAttempt;
import com.yatraflow.payment.enums.PaymentMethod;
import com.yatraflow.payment.enums.PaymentPurpose;
import com.yatraflow.payment.enums.PaymentStatus;
import com.yatraflow.payment.gateway.PaymentProviderResult;
import com.yatraflow.payment.repository.PaymentAttemptRepository;
import com.yatraflow.payment.repository.PaymentRepository;
import com.yatraflow.payment.service.PaymentTransactionService;
import com.yatraflow.pricing.enums.PricingModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentTransactionServiceImpl implements PaymentTransactionService {

    private final PaymentRepository paymentRepository;

    private final PaymentAttemptRepository attemptRepository;

    private final HotelBookingRepository bookingRepository;

    private final CouponReservationService couponReservationService;

    @Override
    @Transactional
    public Payment createPayment(String bookingReference, Long userId, String idempotencyKey, PaymentMethod paymentMethod) {

        validateInitiationRequest(bookingReference,userId,idempotencyKey,paymentMethod);

        Payment existingPayment = paymentRepository.findByIdempotencyKeyAndUserIdWithLock(
                idempotencyKey,userId
        ).orElse(null);

        if(existingPayment != null) {

            validateSamePaymentRequest(existingPayment,bookingReference,paymentMethod);

            return existingPayment;
        }

        HotelBooking booking = bookingRepository.findCustomerBookingWithLock(bookingReference,userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        Instant now = Instant.now();

        if(booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) {

            throw new BusinessException("Booking is not available for payment");
        }

        if(booking.getHoldExpiresAt() == null || !booking.getHoldExpiresAt().isAfter(now)) {

            throw new BusinessException("Booking payment hold has expired");
        }

        if(booking.getTotalAmount() == null || booking.getTotalAmount().signum() <= 0) {

            throw new BusinessException("Invalid booking payable amount");

        }

        boolean alreadyPaid = paymentRepository.existsByModuleAndBookingReferenceAndPaymentStatus(
                PricingModule.HOTEL,
                bookingReference,
                PaymentStatus.SUCCESS
        );

        if(alreadyPaid) {

            throw new BusinessException("Booking  has already  been paid.");
        }


        Payment payment = Payment.builder()
                .user(booking.getUser())
                .module(PricingModule.HOTEL)
                .bookingReference(bookingReference)
                .purpose(PaymentPurpose.BOOKING_PAYMENT)
                .paymentMethod(paymentMethod)
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .paymentStatus(PaymentStatus.INITIATED)
                .idempotencyKey(idempotencyKey)
                .build();

        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        PaymentAttempt attempt = PaymentAttempt.builder()
                .payment(savedPayment)
                .attemptStatus(PaymentStatus.INITIATED)
                .build();

        attemptRepository.save(attempt);


        log.info(
                "Payment initiated. paymentId={}, bookingReference={}, userId={}",
                savedPayment.getId(),
                bookingReference,
                userId
        );

        return savedPayment;
    }

    @Override
    public Payment completePaymentAttempt(Long paymentId, PaymentProviderResult providerResult) {

        if(paymentId == null || providerResult == null){

            throw new IllegalArgumentException("Valid payment completion details are required");
        }

        Payment payment = paymentRepository.findByIdWithLock(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("" +
                        "Payment Not Found."));

        if(payment.getPaymentStatus() == PaymentStatus.SUCCESS){
            return payment;
        }

        if (payment.getPaymentStatus() != PaymentStatus.INITIATED
                && payment.getPaymentStatus() != PaymentStatus.PROCESSING) {

            throw new BusinessException(
                    "Payment cannot be completed from its current state."
            );
        }

        List<PaymentAttempt> attempts =
                attemptRepository.findByPaymentIdWithLock(paymentId);

        if (attempts.isEmpty()) {
            throw new BusinessException(
                    "Payment attempt not found."
            );
        }

        PaymentAttempt attempt = attempts.get(0);

        if (attempt.getAttemptStatus() != PaymentStatus.INITIATED
                && attempt.getAttemptStatus() != PaymentStatus.PROCESSING) {

            throw new BusinessException(
                    "Payment attempt is already completed."
            );
        }

        Instant now = Instant.now();

        payment.setProviderReference(providerResult.providerReference());

        attempt.setProviderReference(providerResult.providerReference());

        attempt.setCompletedAt(now);

        if(!providerResult.successful()) {

            payment.setPaymentStatus(PaymentStatus.FAILED);

            payment.setFailureReason(providerResult.failureReason());

            attempt.setAttemptStatus(PaymentStatus.FAILED);
            attempt.setFailureReason(providerResult.failureReason());

            log.warn(
                    "Payment failed. paymentId={}, bookingReference={}",
                    paymentId,
                    payment.getBookingReference()
            );

            return payment;
        }

        HotelBooking booking = bookingRepository.findByBookingReferenceWithLock(
                payment.getBookingReference()
        ). orElseThrow(() -> new ResourceNotFoundException("" +
                "  \"Booking not found during payment confirmation.\""));

        if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getHoldExpiresAt() == null
                || !booking.getHoldExpiresAt().isAfter(now)) {

            throw new BusinessException(
                    "Booking is no longer eligible for payment confirmation."
            );
        }

        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(now);
        payment.setFailureReason(null);

        attempt.setAttemptStatus(PaymentStatus.SUCCESS);
        attempt.setFailureReason(null);

        booking.setPaymentStatus(
                com.yatraflow.customer.hotel.booking.enums.PaymentStatus.SUCCESS
        );
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(now);
        booking.setHoldExpiresAt(null);
        booking.setPaymentReference(providerResult.providerReference());

        if(booking.getCouponCode() != null && !booking.getCouponCode().isBlank()) {

            couponReservationService.redeemCoupon(
                    PricingModule.HOTEL,booking.getBookingReference()
            );
        }

        log.info( "Payment completed and booking confirmed. paymentId={}, bookingReference={}",
                paymentId, payment.getBookingReference());

        return payment;
    }


    private void validateInitiationRequest(String bookingReference, Long userId,
                                           String idempotencyKey, PaymentMethod paymentMethod) {

        if(bookingReference == null || bookingReference.isBlank()
                || userId == null
                || idempotencyKey == null || idempotencyKey.isBlank()
                || paymentMethod == null
        ) {
            throw new IllegalArgumentException("Invalid payment initiation request");
        }

        if(paymentMethod == PaymentMethod.YATRAFLOW_WALLET) {

            throw new BusinessException("Wallet payment is not available in this payment flow yet.");
        }

    }


    private void validateSamePaymentRequest(Payment existingPayment, String bookingReference,
                                            PaymentMethod paymentMethod) {

        if (!existingPayment.getBookingReference()
                .equals(bookingReference)
                || existingPayment.getPaymentMethod() != paymentMethod
                || existingPayment.getPurpose()
                != PaymentPurpose.BOOKING_PAYMENT) {

            throw new BusinessException(
                    "Idempotency key was already used for a different payment request."
            );
        }
    }


}
