
package com.yatraflow.offer.coupon.repository;

import com.yatraflow.offer.coupon.entity.CouponReservation;
import com.yatraflow.offer.coupon.enums.CouponReservationStatus;
import com.yatraflow.pricing.enums.PricingModule;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CouponReservationRepository
        extends JpaRepository<CouponReservation, Long> {

    boolean existsByModuleAndBookingReference(
            PricingModule module,
            String bookingReference
    );

    Optional<CouponReservation> findByModuleAndBookingReference(
            PricingModule module,
            String bookingReference
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT reservation
            FROM CouponReservation reservation
            JOIN FETCH reservation.coupon
            WHERE reservation.module = :module
              AND reservation.bookingReference = :bookingReference
            """)
    Optional<CouponReservation> findByModuleAndBookingReferenceWithLock(
            @Param("module") PricingModule module,
            @Param("bookingReference") String bookingReference
    );

    long countByCouponIdAndStatus(
            Long couponId,
            CouponReservationStatus status
    );
}
