
package com.yatraflow.payment.repository;

import com.yatraflow.payment.entity.PaymentAttempt;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentAttemptRepository
        extends JpaRepository<PaymentAttempt, Long> {

    List<PaymentAttempt> findByPaymentIdOrderByCreatedAtDesc(
            Long paymentId
    );

    Optional<PaymentAttempt> findByProviderReference(
            String providerReference
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT attempt
            FROM PaymentAttempt attempt
            WHERE attempt.id = :attemptId
            """)
    Optional<PaymentAttempt> findByIdWithLock(
            @Param("attemptId") Long attemptId
    );

    boolean existsByProviderReference(String providerReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT attempt
        FROM PaymentAttempt attempt
        WHERE attempt.payment.id = :paymentId
        ORDER BY attempt.createdAt DESC
        """)
    List<PaymentAttempt> findByPaymentIdWithLock(
            @Param("paymentId") Long paymentId
    );
}
