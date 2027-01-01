
package com.yatraflow.payment.repository;

import com.yatraflow.payment.entity.Payment;
import com.yatraflow.payment.enums.PaymentStatus;
import com.yatraflow.pricing.enums.PricingModule;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByProviderReference(String providerReference);

    Page<Payment> findByUserIdOrderByCreatedAtDesc(
            Long userId,
            Pageable pageable
    );

    boolean existsByModuleAndBookingReferenceAndPaymentStatus(
            PricingModule module,
            String bookingReference,
            PaymentStatus paymentStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT payment
            FROM Payment payment
            WHERE payment.id = :paymentId
            """)
    Optional<Payment> findByIdWithLock(
            @Param("paymentId") Long paymentId
    );

    @Query("""
            SELECT payment
            FROM Payment payment
            WHERE payment.module = :module
              AND payment.bookingReference = :bookingReference
              AND payment.paymentStatus = :status
            """)
    Optional<Payment> findSuccessfulBookingPayment(
            @Param("module") PricingModule module,
            @Param("bookingReference") String bookingReference,
            @Param("status") PaymentStatus status
    );

    Optional<Payment> findByIdempotencyKeyAndUserId(
            String idempotencyKey,
            Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT payment
        FROM Payment payment
        WHERE payment.idempotencyKey = :idempotencyKey
          AND payment.user.id = :userId
        """)
    Optional<Payment> findByIdempotencyKeyAndUserIdWithLock(
            @Param("idempotencyKey") String idempotencyKey,
            @Param("userId") Long userId
    );


}
