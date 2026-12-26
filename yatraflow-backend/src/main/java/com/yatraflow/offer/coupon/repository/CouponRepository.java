package com.yatraflow.offer.coupon.repository;

import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    //Find coupon using case-insensitive code.
    Optional<Coupon> findByCodeIgnoreCase(String code);

    // Check duplicate coupon code during creation/update
    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    // Admin: Paginated coupon listning.
    Page<Coupon> findByStatus(CouponStatus status, Pageable pageable);


    // Customer: Fetch an eligible coupon for the requested pricing context.
    @Query("""
            SELECT c
            FROM Coupon c
            WHERE LOWER(c.code) = LOWER(:code)
              AND c.status = :status
              AND c.startDate <= :date
              AND (c.endDate IS NULL OR c.endDate >= :date)
              AND c.usedCount < c.usageLimit
              AND (
                    c.scope = :globalScope

                    OR (
                        c.scope = :moduleScope
                        AND c.module = :module
                    )

                    OR (
                        c.scope = :hotelScope
                        AND c.module = :module
                        AND :module = :hotelModule
                        AND c.scopeReferenceId = :parentReferenceId
                    )

                    OR (
                        c.scope = :roomTypeScope
                        AND c.module = :module
                        AND :module = :hotelModule
                        AND c.parentReferenceId = :parentReferenceId
                        AND c.scopeReferenceId = :referenceId
                    )
              )
            """)
    Optional<Coupon> findEligibleCoupon(
            @Param("code") String code,
            @Param("status") CouponStatus status,
            @Param("date") LocalDate date,
            @Param("globalScope") PricingScope globalScope,
            @Param("moduleScope") PricingScope moduleScope,
            @Param("hotelScope") PricingScope hotelScope,
            @Param("roomTypeScope") PricingScope roomTypeScope,
            @Param("module") PricingModule module,
            @Param("hotelModule") PricingModule hotelModule,
            @Param("parentReferenceId") Long parentReferenceId,
            @Param("referenceId") Long referenceId
    );


    // Atomically increment usage only if coupon is still available.
    // Version check prevents stale concurrent updates.

    @Modifying
    @Query("""
            UPDATE Coupon c
            SET c.usedCount = c.usedCount + 1,
                c.version = c.version + 1
            WHERE c.id = :couponId
              AND c.version = :version
              AND c.status = :status
              AND c.usedCount < c.usageLimit
            """)
    int incrementUsageIfAvailable(
            @Param("couponId") Long couponId,
            @Param("version") Long version,
            @Param("status") CouponStatus status
    );

}
