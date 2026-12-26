
package com.yatraflow.offer.coupon.repository;

import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CouponRepositoryTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("yatraflow_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {

        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name",
                postgres::getDriverClassName);
    }

    @Autowired
    private CouponRepository couponRepository;

    private final LocalDate today = LocalDate.now();

    private Optional<Coupon> findCoupon(
            String code,
            Long hotelId,
            Long roomTypeId
    ) {
        return couponRepository.findEligibleCoupon(
                code,
                CouponStatus.ACTIVE,
                today,
                PricingScope.GLOBAL,
                PricingScope.MODULE,
                PricingScope.HOTEL,
                PricingScope.ROOM_TYPE,
                PricingModule.HOTEL,
                PricingModule.HOTEL,
                hotelId,
                roomTypeId
        );
    }

    private Coupon createCoupon(
            String code,
            PricingScope scope,
            PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId,
            CouponStatus status,
            LocalDate startDate,
            LocalDate endDate,
            Integer usageLimit,
            Integer usedCount
    ) {

        return Coupon.builder()
                .code(code)
                .name(code + " Test Coupon")
                .discountType(PromotionDiscountType.FIXED)
                .discountValue(new BigDecimal("100"))
                .minimumBookingAmount(new BigDecimal("500"))
                .scope(scope)
                .module(module)
                .parentReferenceId(parentReferenceId)
                .scopeReferenceId(scopeReferenceId)
                .stackingPolicy(PromotionStackingPolicy.STACKABLE)
                .startDate(startDate)
                .endDate(endDate)
                .usageLimit(usageLimit)
                .usedCount(usedCount)
                .status(status)
                .build();
    }

    @Test
    void findEligibleCoupon_shouldFindGlobalCoupon() {

        couponRepository.save(createCoupon(
                "GLOBAL100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("GLOBAL100", 10L, 1L).isPresent());
    }

    @Test
    void findEligibleCoupon_shouldFindModuleCoupon() {

        couponRepository.save(createCoupon(
                "HOTEL100",
                PricingScope.MODULE,
                PricingModule.HOTEL,
                null,
                null,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("HOTEL100", 10L, 1L).isPresent());
    }

    @Test
    void findEligibleCoupon_shouldFindMatchingHotelCoupon() {

        couponRepository.save(createCoupon(
                "HOTEL10",
                PricingScope.HOTEL,
                PricingModule.HOTEL,
                null,
                10L,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("HOTEL10", 10L, 1L).isPresent());
        assertTrue(findCoupon("HOTEL10", 20L, 1L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldFindMatchingRoomTypeCoupon() {

        couponRepository.save(createCoupon(
                "ROOM10",
                PricingScope.ROOM_TYPE,
                PricingModule.HOTEL,
                10L,
                1L,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("ROOM10", 10L, 1L).isPresent());

        assertTrue(findCoupon("ROOM10", 20L, 1L).isEmpty());

        assertTrue(findCoupon("ROOM10", 10L, 2L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldIgnoreInactiveCoupon() {

        couponRepository.save(createCoupon(
                "INACTIVE100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.INACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("INACTIVE100", 10L, 1L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldIgnoreExpiredCoupon() {

        couponRepository.save(createCoupon(
                "EXPIRED100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.ACTIVE,
                today.minusDays(10),
                today.minusDays(1),
                100,
                0
        ));

        assertTrue(findCoupon("EXPIRED100", 10L, 1L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldIgnoreCouponNotYetStarted() {

        couponRepository.save(createCoupon(
                "FUTURE100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.ACTIVE,
                today.plusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("FUTURE100", 10L, 1L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldIgnoreExhaustedCoupon() {

        couponRepository.save(createCoupon(
                "EXHAUSTED100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                10,
                10
        ));

        assertTrue(findCoupon("EXHAUSTED100", 10L, 1L).isEmpty());
    }

    @Test
    void findEligibleCoupon_shouldMatchCodeCaseInsensitively() {

        couponRepository.save(createCoupon(
                "LOWER100",
                PricingScope.GLOBAL,
                null,
                null,
                null,
                CouponStatus.ACTIVE,
                today.minusDays(1),
                today.plusDays(10),
                100,
                0
        ));

        assertTrue(findCoupon("lower100", 10L, 1L).isPresent());
    }

    @Test
    void findEligibleCoupon_shouldIgnoreUnknownCoupon() {

        assertTrue(findCoupon("DOESNOTEXIST", 10L, 1L).isEmpty());
    }
}
