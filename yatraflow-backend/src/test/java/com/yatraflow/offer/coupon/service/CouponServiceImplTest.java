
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
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceImplTest {

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponMapper couponMapper;

    @InjectMocks
    private CouponServiceImpl couponService;

    private CouponRequest request;
    private Coupon coupon;
    private CouponResponse response;

    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {

        request = CouponRequest.builder()
                .code("SAVE100")
                .name("Save 100")
                .description("Flat discount coupon")
                .discountType(PromotionDiscountType.FIXED)
                .discountValue(new BigDecimal("100.00"))
                .minimumBookingAmount(new BigDecimal("1000.00"))
                .scope(PricingScope.GLOBAL)
                .stackingPolicy(PromotionStackingPolicy.EXCLUSIVE)
                .startDate(today)
                .endDate(today.plusDays(30))
                .usageLimit(100)
                .status(CouponStatus.ACTIVE)
                .build();

        coupon = Coupon.builder()
                .id(1L)
                .code("SAVE100")
                .name("Save 100")
                .description("Flat discount coupon")
                .discountType(PromotionDiscountType.FIXED)
                .discountValue(new BigDecimal("100.00"))
                .minimumBookingAmount(new BigDecimal("1000.00"))
                .scope(PricingScope.GLOBAL)
                .stackingPolicy(PromotionStackingPolicy.EXCLUSIVE)
                .startDate(today)
                .endDate(today.plusDays(30))
                .usageLimit(100)
                .usedCount(0)
                .status(CouponStatus.ACTIVE)
                .version(0L)
                .build();

        response = new CouponResponse(
                1L,
                "SAVE100",
                "Save 100",
                "Flat discount coupon",
                PromotionDiscountType.FIXED,
                new BigDecimal("100.00"),
                null,
                new BigDecimal("1000.00"),
                PricingScope.GLOBAL,
                null,
                null,
                null,
                PromotionStackingPolicy.EXCLUSIVE,
                today,
                today.plusDays(30),
                100,
                0,
                CouponStatus.ACTIVE,
                0L,
                Instant.now(),
                Instant.now()
        );
    }

    // CREATE

    @Test
    void createCoupon_shouldCreateSuccessfully() {

        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.empty());

        when(couponMapper.toEntity(request)).thenReturn(coupon);
        when(couponRepository.saveAndFlush(any(Coupon.class)))
                .thenReturn(coupon);
        when(couponMapper.toResponse(coupon)).thenReturn(response);

        CouponResponse result = couponService.createCoupon(request);

        assertNotNull(result);
        assertEquals("SAVE100", result.code());

        verify(couponRepository).saveAndFlush(argThat(saved ->
                "SAVE100".equals(saved.getCode())
                        && saved.getUsedCount() == 0
        ));
    }

    @Test
    void createCoupon_shouldNormalizeCodeAndName() {

        request.setCode(" save100 ");
        request.setName("  Save 100  ");

        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.empty());
        when(couponMapper.toEntity(request)).thenReturn(coupon);
        when(couponRepository.saveAndFlush(any())).thenReturn(coupon);
        when(couponMapper.toResponse(coupon)).thenReturn(response);

        couponService.createCoupon(request);

        verify(couponRepository).saveAndFlush(argThat(saved ->
                "SAVE100".equals(saved.getCode())
                        && "Save 100".equals(saved.getName())
        ));
    }

    @Test
    void createCoupon_shouldRejectNullRequest() {

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(null)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectDuplicateCode() {

        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.of(coupon));

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectPercentageAbove100() {

        request.setDiscountType(PromotionDiscountType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("101"));

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectMaximumDiscountForFixedCoupon() {

        request.setMaximumDiscountAmount(new BigDecimal("500"));

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectInvalidDateRange() {

        request.setEndDate(today.minusDays(1));

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectInvalidGlobalScopeReferences() {

        request.setScopeReferenceId(10L);

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectModuleScopeWithoutModule() {

        request.setScope(PricingScope.MODULE);

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCoupon_shouldRejectUnsupportedModule() {

        request.setScope(PricingScope.MODULE);
        request.setModule(null);

        assertThrows(
                BusinessException.class,
                () -> couponService.createCoupon(request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    // UPDATE

    @Test
    void updateCoupon_shouldUpdateSuccessfully() {

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.saveAndFlush(coupon))
                .thenReturn(coupon);
        when(couponMapper.toResponse(coupon))
                .thenReturn(response);

        CouponResponse result =
                couponService.updateCoupon(1L, request);

        assertNotNull(result);

        verify(couponMapper).updateEntity(request, coupon);
        verify(couponRepository).saveAndFlush(coupon);
    }

    @Test
    void updateCoupon_shouldPreserveUsedCount() {

        coupon.setUsedCount(20);

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.saveAndFlush(coupon))
                .thenReturn(coupon);
        when(couponMapper.toResponse(coupon))
                .thenReturn(response);

        couponService.updateCoupon(1L, request);

        assertEquals(20, coupon.getUsedCount());
    }

    @Test
    void updateCoupon_shouldRejectUsageLimitBelowRedeemedCount() {

        coupon.setUsedCount(20);
        request.setUsageLimit(10);

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.of(coupon));

        assertThrows(
                BusinessException.class,
                () -> couponService.updateCoupon(1L, request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCoupon_shouldRejectCouponNotFound() {

        when(couponRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> couponService.updateCoupon(99L, request)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCoupon_shouldHandleOptimisticLockFailure() {

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.findByCodeIgnoreCase("SAVE100"))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.saveAndFlush(coupon))
                .thenThrow(new OptimisticLockingFailureException("Concurrent update"));

        assertThrows(
                BusinessException.class,
                () -> couponService.updateCoupon(1L, request)
        );
    }

    // GET

    @Test
    void getCouponById_shouldReturnCoupon() {

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponMapper.toResponse(coupon))
                .thenReturn(response);

        assertNotNull(couponService.getCouponById(1L));
    }

    @Test
    void getCouponById_shouldThrowWhenNotFound() {

        when(couponRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> couponService.getCouponById(99L)
        );
    }

    @Test
    void getAllCoupons_shouldReturnPaginatedResults() {

        var pageable = PageRequest.of(0, 10);

        when(couponRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(coupon)));

        when(couponMapper.toResponse(coupon))
                .thenReturn(response);

        var result = couponService.getAllCoupons(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("SAVE100", result.getContent().get(0).code());
    }

    // ACTIVATE / DEACTIVATE

    @Test
    void activateCoupon_shouldActivateInactiveCoupon() {

        coupon.setStatus(CouponStatus.INACTIVE);

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.saveAndFlush(coupon))
                .thenReturn(coupon);

        couponService.activateCoupon(1L);

        assertEquals(CouponStatus.ACTIVE, coupon.getStatus());
    }

    @Test
    void activateCoupon_shouldRejectExpiredCoupon() {

        coupon.setStatus(CouponStatus.INACTIVE);
        coupon.setEndDate(today.minusDays(1));

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));

        assertThrows(
                BusinessException.class,
                () -> couponService.activateCoupon(1L)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void activateCoupon_shouldRejectExhaustedCoupon() {

        coupon.setStatus(CouponStatus.INACTIVE);
        coupon.setUsedCount(100);

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));

        assertThrows(
                BusinessException.class,
                () -> couponService.activateCoupon(1L)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivateCoupon_shouldDeactivateActiveCoupon() {

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));
        when(couponRepository.saveAndFlush(coupon))
                .thenReturn(coupon);

        couponService.deactivateCoupon(1L);

        assertEquals(CouponStatus.INACTIVE, coupon.getStatus());
    }

    @Test
    void deactivateCoupon_shouldRejectAlreadyInactiveCoupon() {

        coupon.setStatus(CouponStatus.INACTIVE);

        when(couponRepository.findById(1L))
                .thenReturn(Optional.of(coupon));

        assertThrows(
                BusinessException.class,
                () -> couponService.deactivateCoupon(1L)
        );

        verify(couponRepository, never()).saveAndFlush(any());
    }
}
