
package com.yatraflow.customer.hotel.booking.repository;

import com.yatraflow.customer.hotel.booking.entity.HotelBooking;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface HotelBookingRepository
        extends JpaRepository<HotelBooking, Long>,
        JpaSpecificationExecutor<HotelBooking> {

    // Customer booking history with required relationships loaded.
    @EntityGraph(attributePaths = {
            "roomType",
            "roomType.hotel"
    })
    Page<HotelBooking> findByUserIdOrderByCreatedAtDesc(
            Long userId,
            Pageable pageable
    );

    // Ownership-safe booking lookup.
    @EntityGraph(attributePaths = {
            "roomType",
            "roomType.hotel"
    })
    Optional<HotelBooking> findByBookingReferenceAndUserId(
            String bookingReference,
            Long userId
    );

    // Internal lifecycle lookup only.
    Optional<HotelBooking> findByBookingReference(
            String bookingReference
    );

    boolean existsByBookingReference(String bookingReference);

    // Expired pending reservations.
    List<HotelBooking> findByBookingStatusAndHoldExpiresAtBefore(
            BookingStatus bookingStatus,
            Instant expiryTime
    );

    // Customer-scoped dynamic search with pagination.
    @Override
    @EntityGraph(attributePaths = {
            "roomType",
            "roomType.hotel"
    })
    Page<HotelBooking> findAll(
            Specification<HotelBooking> specification,
            Pageable pageable
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT booking
        FROM HotelBooking booking
        WHERE booking.bookingReference = :reference
          AND booking.user.id = :userId
        """)
    Optional<HotelBooking> findCustomerBookingWithLock(
            @Param("reference") String reference,
            @Param("userId") Long userId
    );

    List<HotelBooking> findTop100ByBookingStatusAndHoldExpiresAtLessThanEqualOrderByHoldExpiresAtAsc(
            BookingStatus bookingStatus,
            Instant expiryTime
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT booking
        FROM HotelBooking booking
        WHERE booking.bookingReference = :reference
        """)
    Optional<HotelBooking> findByBookingReferenceWithLock(
            @Param("reference") String reference
    );
}
