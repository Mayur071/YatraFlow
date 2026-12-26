package com.yatraflow.pricing.engine;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.offer.coupon.entity.Coupon;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.coupon.repository.CouponRepository;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.offer.promotion.service.AutomaticPromotionRuleService;
import com.yatraflow.pricing.dto.PricingCalculationRequest;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.enums.FeeType;
import com.yatraflow.pricing.fee.service.PlatformFeeRuleService;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import com.yatraflow.pricing.tax.service.TaxRuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PricingEngineImplTest {

    @Mock
    private PlatformFeeRuleService platformFeeRuleService;

    @Mock
    private TaxRuleService taxRuleService;

    @Mock
    private AutomaticPromotionRuleService promotionRuleService;

    @Mock
    private CouponRepository couponRepository;

    @InjectMocks
    private PricingEngineImpl pricingEngine;

    private PricingCalculationRequest request;

 @BeforeEach
    void setUp(){

     request = PricingCalculationRequest.builder()
             .module(com.yatraflow.pricing.enums.PricingModule.HOTEL)
             .referenceId(1L)
             .parentReferenceId(10L)
             .baseAmount(new BigDecimal("1000.00"))
             .currency(Currency.getInstance("INR"))
             .calculationDate(LocalDate.of(2026,12,25))
             .build();

    }

    @Test
    void calculate_shouldReturnBaseAmountWhenNoRulesApply() {

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());

        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());

        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

     var result = pricingEngine.calculate(request);

        assertEquals(new BigDecimal("1000.00"), result.baseAmount());
        assertEquals(0, result.discountAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.feeAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.taxAmount().compareTo(BigDecimal.ZERO));
        assertEquals(new BigDecimal("1000.00"), result.payableAmount());

        assertEquals(request.getModule(), result.module());
        assertEquals(request.getReferenceId(), result.referenceId());
        assertEquals(Currency.getInstance("INR"), result.currency());


    }

    @Test
    void calculate_shouldRejectNegativeBaseAmount() {

     request.setBaseAmount(new BigDecimal("-100"));

     assertThrows(
             com.yatraflow.exception.BusinessException.class,
             () -> pricingEngine.calculate(request)
     );

     verifyNoInteractions(
             promotionRuleService,platformFeeRuleService, taxRuleService
     );
    }

    @Test
    void calculate_shouldRejectCouponUntilCouponIntegrationExists() {

     request.setCouponCode("SAVE100");

     assertThrows(
             com.yatraflow.exception.BusinessException.class,
             () ->pricingEngine.calculate(request)
     );


     verifyNoInteractions(promotionRuleService, platformFeeRuleService, taxRuleService);
    }



    @Test
    void calculate_shouldApplyFixedCouponDiscount() {

        request.setCouponCode("SAVE100");

        Coupon coupon = createCoupon(
                "SAVE100",
                PromotionDiscountType.FIXED,
                "100",
                null,
                "500",
                PromotionStackingPolicy.STACKABLE
        );

        mockEligibleCoupon(coupon);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("100.00")));

        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("900.00")));

        verify(couponRepository).findEligibleCoupon(
                eq("SAVE100"),
                eq(CouponStatus.ACTIVE),
                eq(request.getCalculationDate()),
                eq(PricingScope.GLOBAL),
                eq(PricingScope.MODULE),
                eq(PricingScope.HOTEL),
                eq(PricingScope.ROOM_TYPE),
                eq(PricingModule.HOTEL),
                eq(PricingModule.HOTEL),
                eq(10L),
                eq(1L)
        );
    }

    @Test
    void calculate_shouldApplyPercentageCouponWithMaximumDiscountCap() {

        request.setCouponCode("SAVE20");

        Coupon coupon = createCoupon(
                "SAVE20",
                PromotionDiscountType.PERCENTAGE,
                "20",
                "150",
                "500",
                PromotionStackingPolicy.STACKABLE
        );

        mockEligibleCoupon(coupon);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("150.00")));

        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("850.00")));
    }

    @Test
    void calculate_shouldThrowExceptionWhenCouponIsNotAvailable() {

        request.setCouponCode("INVALID");

        when(couponRepository.findEligibleCoupon(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        )).thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> pricingEngine.calculate(request)
        );

        verifyNoInteractions(
                promotionRuleService,
                platformFeeRuleService,
                taxRuleService
        );
    }

    @Test
    void calculate_shouldThrowExceptionWhenMinimumBookingAmountIsNotMet() {

        request.setCouponCode("MIN1500");

        Coupon coupon = createCoupon(
                "MIN1500",
                PromotionDiscountType.FIXED,
                "100",
                null,
                "1500",
                PromotionStackingPolicy.STACKABLE
        );

        mockEligibleCoupon(coupon);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());

        assertThrows(
                BusinessException.class,
                () -> pricingEngine.calculate(request)
        );
    }

    @Test
    void calculate_shouldApplyExclusiveCouponWithoutAutomaticPromotions() {

        request.setCouponCode("EXCLUSIVE100");

        Coupon coupon = createCoupon(
                "EXCLUSIVE100",
                PromotionDiscountType.FIXED,
                "100",
                null,
                "500",
                PromotionStackingPolicy.EXCLUSIVE
        );

        mockEligibleCoupon(coupon);

        var promotion = createPromotion(
                90L,
                "AUTO100",
                PromotionDiscountType.FIXED,
                "200",
                null,
                "500",
                PricingScope.GLOBAL,
                null,
                null,
                PromotionStackingPolicy.STACKABLE,
                1,
                LocalDate.of(2026, 12, 1),
                null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        // Exclusive coupon applies; automatic promotion is skipped.
        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("100.00")));

        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("900.00")));
    }

    @Test
    void calculate_shouldStackCouponAfterAutomaticPromotion() {

        request.setCouponCode("STACK50");

        Coupon coupon = createCoupon(
                "STACK50",
                PromotionDiscountType.FIXED,
                "50",
                null,
                "500",
                PromotionStackingPolicy.STACKABLE
        );

        mockEligibleCoupon(coupon);

        var promotion = createPromotion(
                91L,
                "AUTO100",
                PromotionDiscountType.FIXED,
                "100",
                null,
                "500",
                PricingScope.GLOBAL,
                null,
                null,
                PromotionStackingPolicy.STACKABLE,
                1,
                LocalDate.of(2026, 12, 1),
                null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        // 1000 - 100 automatic promotion - 50 coupon.
        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("150.00")));

        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("850.00")));
    }


    @Test
    void calculate_shouldApplyPercentagePromotionWithMaximumDiscountCap() {

        var promotion = new AutomaticPromotionRuleResponse(
                2L,
                "Festive Sale",
                "FESTIVE20",
                PromotionDiscountType.PERCENTAGE,
                new BigDecimal("20"),
                new BigDecimal("150"),
                new BigDecimal("500"),
                PricingScope.GLOBAL,
                null,
                null,
                null,
                PromotionStackingPolicy.STACKABLE,
                LocalDate.of(2026, 12, 1),
                null,
                true,
                1,
                0L,
                Instant.now(),
                Instant.now()
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));

        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());

        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(
                0,
                result.discountAmount().compareTo(new BigDecimal("150.00"))
        );

        assertEquals(
                0,
                result.payableAmount().compareTo(new BigDecimal("850.00"))
        );
    }


    @Test
    void calculate_shouldNotApplyPromotionWhenMinimumBookingAmountIsNotExceeded() {
        var promotion = createPromotion(
                3L, "MIN500", PromotionDiscountType.FIXED,
                "100", null, "1000",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        request.setBaseAmount(new BigDecimal("1000"));

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        // Current implementation uses strictly greater than (>).
        assertEquals(0, result.discountAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldNotApplyPromotionOutsideEffectiveDate() {
        var promotion = createPromotion(
                4L, "EXPIRED", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 26),
                LocalDate.of(2026, 12, 30)
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldApplyOnlyHighestPriorityExclusivePromotion() {
        var exclusive = createPromotion(
                5L, "EXCLUSIVE", PromotionDiscountType.FIXED,
                "200", null, "500",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.EXCLUSIVE, 10,
                LocalDate.of(2026, 12, 1), null
        );

        var stackable = createPromotion(
                6L, "STACKABLE", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.STACKABLE, 5,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(stackable, exclusive));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(new BigDecimal("200.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("800.00")));
    }

    @Test
    void calculate_shouldApplyMultipleStackablePromotionsSequentially() {
        var first = createPromotion(
                7L, "FIRST", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.STACKABLE, 10,
                LocalDate.of(2026, 12, 1), null
        );

        var second = createPromotion(
                8L, "SECOND", PromotionDiscountType.FIXED,
                "50", null, "500",
                PricingScope.GLOBAL, null, null,
                PromotionStackingPolicy.STACKABLE, 5,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(second, first));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(new BigDecimal("150.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("850.00")));
    }

    @Test
    void calculate_shouldNotApplyPromotionForDifferentModule() {
        var promotion = createPromotion(
                9L, "FLIGHT_ONLY", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.MODULE, PricingModule.FLIGHT, null,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldApplyPromotionWhenScopeIsModuleAndModuleMatches() {
        var promotion = createPromotion(
                10L, "HOTEL_ONLY", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.MODULE, PricingModule.HOTEL, null,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("900.00")));
    }

    @Test
    void calculate_shouldApplyFixedPlatformFee() {
        var fee = mock(PlatformFeeRuleResponse.class);

        lenient().when(fee.scope()).thenReturn(PricingScope.GLOBAL);
        lenient().when(fee.feeType()).thenReturn(FeeType.FIXED);
        lenient().when(fee.amount()).thenReturn(new BigDecimal("50"));
        lenient().when(fee.feeCode()).thenReturn("PLATFORM_FEE");
        lenient().when(fee.name()).thenReturn("Platform Fee");
        lenient().when(fee.priority()).thenReturn(1);
        lenient().when(fee.id()).thenReturn(1L);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of(fee));
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.feeAmount().compareTo(new BigDecimal("50.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1050.00")));
    }

    @Test
    void calculate_shouldApplyPercentagePlatformFee() {
        var fee = mock(PlatformFeeRuleResponse.class);

        lenient().when(fee.scope()).thenReturn(PricingScope.GLOBAL);
        lenient().when(fee.feeType()).thenReturn(FeeType.PERCENTAGE);
        lenient().when(fee.amount()).thenReturn(new BigDecimal("10"));
        lenient().when(fee.feeCode()).thenReturn("SERVICE_FEE");
        lenient().when(fee.name()).thenReturn("Service Fee");
        lenient().when(fee.priority()).thenReturn(1);
        lenient().when(fee.id()).thenReturn(1L);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of(fee));
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.feeAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1100.00")));
    }

    @Test
    void calculate_shouldIgnorePlatformFeeForDifferentModule() {
        var fee = mock(PlatformFeeRuleResponse.class);

        lenient().when(fee.scope()).thenReturn(PricingScope.MODULE);
        lenient().when(fee.module()).thenReturn(PricingModule.FLIGHT);
        lenient().when(fee.feeType()).thenReturn(FeeType.FIXED);
        lenient().when(fee.amount()).thenReturn(new BigDecimal("50"));
        lenient().when(fee.priority()).thenReturn(1);
        lenient().when(fee.id()).thenReturn(1L);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of(fee));
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.feeAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldApplyExclusiveTax() {
        var tax = mock(TaxRuleResponse.class);

        lenient().when(tax.scope()).thenReturn(PricingScope.GLOBAL);
        lenient().when(tax.rate()).thenReturn(new BigDecimal("18"));
        lenient().when(tax.treatment()).thenReturn(TaxTreatment.EXCLUSIVE);
        lenient().when(tax.appliesToFees()).thenReturn(false);
        lenient().when(tax.taxCode()).thenReturn("GST");
        lenient().when(tax.name()).thenReturn("GST");
        lenient().when(tax.priority()).thenReturn(1);
        lenient().when(tax.id()).thenReturn(1L);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of(tax));

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.taxAmount().compareTo(new BigDecimal("180.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1180.00")));
    }

    @Test
    void calculate_shouldExtractInclusiveTaxWithoutAddingItAgain() {
        var tax = mock(TaxRuleResponse.class);

        lenient().when(tax.scope()).thenReturn(PricingScope.GLOBAL);
        lenient().when(tax.rate()).thenReturn(new BigDecimal("18"));
        lenient().when(tax.treatment()).thenReturn(TaxTreatment.INCLUSIVE);
        lenient().when(tax.appliesToFees()).thenReturn(false);
        lenient().when(tax.taxCode()).thenReturn("GST");
        lenient().when(tax.name()).thenReturn("GST");
        lenient().when(tax.priority()).thenReturn(1);
        lenient().when(tax.id()).thenReturn(1L);

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of(tax));

        var result = pricingEngine.calculate(request);

        // 1000 * 18 / 118 = 152.54
        assertEquals(0, result.taxAmount().compareTo(new BigDecimal("152.54")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldIncludePlatformFeeInTaxBaseWhenConfigured() {
        var fee = mock(PlatformFeeRuleResponse.class);

        when(fee.scope()).thenReturn(PricingScope.GLOBAL);
        when(fee.feeType()).thenReturn(FeeType.FIXED);
        when(fee.amount()).thenReturn(new BigDecimal("100"));
        when(fee.feeCode()).thenReturn("FEE");
        when(fee.name()).thenReturn("Platform Fee");

        var tax = mock(TaxRuleResponse.class);

        when(tax.scope()).thenReturn(PricingScope.GLOBAL);
        when(tax.rate()).thenReturn(new BigDecimal("10"));
        when(tax.treatment()).thenReturn(TaxTreatment.EXCLUSIVE);
        when(tax.appliesToFees()).thenReturn(true);
        when(tax.taxCode()).thenReturn("GST");
        when(tax.name()).thenReturn("GST");

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of(fee));
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of(tax));

        var result = pricingEngine.calculate(request);

        // Tax base = 1000 + 100; tax = 110; payable = 1210.
        assertEquals(0, result.feeAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.taxAmount().compareTo(new BigDecimal("110.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1210.00")));
    }


    @Test
    void calculate_shouldNotIncludePlatformFeeInTaxBaseWhenNotConfigured() {
        var fee = mock(PlatformFeeRuleResponse.class);

        when(fee.scope()).thenReturn(PricingScope.GLOBAL);
        when(fee.feeType()).thenReturn(FeeType.FIXED);
        when(fee.amount()).thenReturn(new BigDecimal("100"));
        when(fee.feeCode()).thenReturn("FEE");
        when(fee.name()).thenReturn("Platform Fee");

        var tax = mock(TaxRuleResponse.class);

        when(tax.scope()).thenReturn(PricingScope.GLOBAL);
        when(tax.rate()).thenReturn(new BigDecimal("10"));
        when(tax.treatment()).thenReturn(TaxTreatment.EXCLUSIVE);
        when(tax.appliesToFees()).thenReturn(false);
        when(tax.taxCode()).thenReturn("GST");
        when(tax.name()).thenReturn("GST");

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of(fee));
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of(tax));

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.taxAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1200.00")));
    }

    @Test
    void calculate_shouldReturnBaseAmountWhenRuleListsAreNull() {
        when(promotionRuleService.getActivePromotions(any())).thenReturn(null);
        when(platformFeeRuleService.getActiveFeeRules(any())).thenReturn(null);
        when(taxRuleService.getActiveTaxRules(any())).thenReturn(null);

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.feeAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.taxAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void calculate_shouldUseCurrentDateWhenCalculationDateIsNull() {
        request.setCalculationDate(null);

        when(promotionRuleService.getActivePromotions(any())).thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any())).thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any())).thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(LocalDate.now(), result.calculationDate());
    }



    private AutomaticPromotionRuleResponse createPromotion(
            Long id,
            String code,
            PromotionDiscountType discountType,
            String discountValue,
            String maximumDiscount,
            String minimumBookingAmount,
            PricingScope scope,
            PricingModule module,
            Long scopeReferenceId,
            PromotionStackingPolicy stackingPolicy,
            Integer priority,
            LocalDate effectiveFrom,
            LocalDate effectiveTo
    ) {
        return createScopedPromotion(
                id, code, discountType, discountValue,
                maximumDiscount, minimumBookingAmount,
                scope, module, null, scopeReferenceId,
                stackingPolicy, priority, effectiveFrom, effectiveTo
        );
    }


    @Test
    void calculate_shouldApplyHotelSpecificPromotionOnlyForMatchingHotel() {

        var matching = createScopedPromotion(
                20L, "HOTEL10", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.HOTEL, PricingModule.HOTEL,
                null, 10L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        var wrongHotel = createScopedPromotion(
                21L, "OTHER10", PromotionDiscountType.FIXED,
                "200", null, "500",
                PricingScope.HOTEL, PricingModule.HOTEL,
                null, 99L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(matching, wrongHotel));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("900.00")));
    }

    @Test
    void calculate_shouldApplyRoomTypePromotionOnlyForMatchingHotelAndRoomType() {

        var matching = createScopedPromotion(
                22L, "ROOM10", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.ROOM_TYPE, PricingModule.HOTEL,
                10L, 1L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        var wrongHotel = createScopedPromotion(
                23L, "WRONG_HOTEL", PromotionDiscountType.FIXED,
                "200", null, "500",
                PricingScope.ROOM_TYPE, PricingModule.HOTEL,
                99L, 1L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        var wrongRoomType = createScopedPromotion(
                24L, "WRONG_ROOM", PromotionDiscountType.FIXED,
                "300", null, "500",
                PricingScope.ROOM_TYPE, PricingModule.HOTEL,
                10L, 99L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(matching, wrongHotel, wrongRoomType));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("100.00")));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("900.00")));
    }

    @Test
    void calculate_shouldNotApplyHotelSpecificRuleToDifferentModule() {

        request.setModule(PricingModule.FLIGHT);

        var promotion = createScopedPromotion(
                25L, "HOTEL_ONLY", PromotionDiscountType.FIXED,
                "100", null, "500",
                PricingScope.HOTEL, PricingModule.HOTEL,
                null, 10L,
                PromotionStackingPolicy.STACKABLE, 1,
                LocalDate.of(2026, 12, 1), null
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of(promotion));
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(BigDecimal.ZERO));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("1000.00")));
    }


    @Test
    void calculate_shouldApplyGlobalHotelAndRoomTypeFees() {

        var fees = List.of(
                createFee(PricingScope.GLOBAL, null, null, null, "10", 30L),
                createFee(PricingScope.HOTEL, PricingModule.HOTEL, null, 10L, "20", 31L),
                createFee(PricingScope.ROOM_TYPE, PricingModule.HOTEL, 10L, 1L, "30", 32L),
                createFee(PricingScope.HOTEL, PricingModule.HOTEL, null, 99L, "500", 33L)
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(fees);
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.feeAmount()
                .compareTo(new BigDecimal("60.00")));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("1060.00")));
    }

    @Test
    void calculate_shouldApplyGlobalHotelAndRoomTypeTaxes() {

        var taxes = List.of(
                createTax(PricingScope.GLOBAL, null, null, null, "1", 40L),
                createTax(PricingScope.HOTEL, PricingModule.HOTEL, null, 10L, "2", 41L),
                createTax(PricingScope.ROOM_TYPE, PricingModule.HOTEL, 10L, 1L, "3", 42L),
                createTax(PricingScope.ROOM_TYPE, PricingModule.HOTEL, 99L, 1L, "50", 43L)
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(List.of());
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(taxes);

        var result = pricingEngine.calculate(request);

        // 1% + 2% + 3% of 1000 = 60.
        assertEquals(0, result.taxAmount()
                .compareTo(new BigDecimal("60.00")));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("1060.00")));
    }

    @Test
    void calculate_shouldApplyGlobalHotelAndRoomTypePromotionsTogether() {

        var promotions = List.of(
                createScopedPromotion(
                        50L, "GLOBAL", PromotionDiscountType.FIXED,
                        "50", null, "500",
                        PricingScope.GLOBAL, null, null, null,
                        PromotionStackingPolicy.STACKABLE, 3,
                        LocalDate.of(2026, 12, 1), null
                ),
                createScopedPromotion(
                        51L, "HOTEL", PromotionDiscountType.FIXED,
                        "100", null, "500",
                        PricingScope.HOTEL, PricingModule.HOTEL,
                        null, 10L,
                        PromotionStackingPolicy.STACKABLE, 2,
                        LocalDate.of(2026, 12, 1), null
                ),
                createScopedPromotion(
                        52L, "ROOM", PromotionDiscountType.FIXED,
                        "150", null, "500",
                        PricingScope.ROOM_TYPE, PricingModule.HOTEL,
                        10L, 1L,
                        PromotionStackingPolicy.STACKABLE, 1,
                        LocalDate.of(2026, 12, 1), null
                )
        );

        when(promotionRuleService.getActivePromotions(any()))
                .thenReturn(promotions);
        when(platformFeeRuleService.getActiveFeeRules(any()))
                .thenReturn(List.of());
        when(taxRuleService.getActiveTaxRules(any()))
                .thenReturn(List.of());

        var result = pricingEngine.calculate(request);

        assertEquals(0, result.discountAmount()
                .compareTo(new BigDecimal("300.00")));
        assertEquals(0, result.payableAmount()
                .compareTo(new BigDecimal("700.00")));
    }



    private AutomaticPromotionRuleResponse createScopedPromotion(
            Long id,
            String code,
            PromotionDiscountType discountType,
            String discountValue,
            String maximumDiscount,
            String minimumBookingAmount,
            PricingScope scope,
            PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId,
            PromotionStackingPolicy stackingPolicy,
            Integer priority,
            LocalDate effectiveFrom,
            LocalDate effectiveTo
    ) {
        return new AutomaticPromotionRuleResponse(
                id,
                code,
                code,
                discountType,
                new BigDecimal(discountValue),
                maximumDiscount == null ? null : new BigDecimal(maximumDiscount),
                new BigDecimal(minimumBookingAmount),
                scope,
                module,
                parentReferenceId,
                scopeReferenceId,
                stackingPolicy,
                effectiveFrom,
                effectiveTo,
                true,
                priority,
                0L,
                Instant.now(),
                Instant.now()
        );
    }



    private PlatformFeeRuleResponse createFee(
            PricingScope scope,
            PricingModule module,
            Long parentId,
            Long scopeId,
            String amount,
            Long id
    ) {
        var fee = mock(
                PlatformFeeRuleResponse.class,
                org.mockito.Mockito.withSettings().lenient()
        );

        when(fee.scope()).thenReturn(scope);
        when(fee.module()).thenReturn(module);
        when(fee.parentReferenceId()).thenReturn(parentId);
        when(fee.scopeReferenceId()).thenReturn(scopeId);
        when(fee.feeType()).thenReturn(FeeType.FIXED);
        when(fee.amount()).thenReturn(new BigDecimal(amount));
        when(fee.feeCode()).thenReturn("TEST_FEE_" + id);
        when(fee.name()).thenReturn("Test Fee");
        when(fee.priority()).thenReturn(1);
        when(fee.id()).thenReturn(id);

        return fee;
    }


    private TaxRuleResponse createTax(
            PricingScope scope,
            PricingModule module,
            Long parentId,
            Long scopeId,
            String rate,
            Long id
    ) {
        var tax = mock(
                TaxRuleResponse.class,
                org.mockito.Mockito.withSettings().lenient()
        );

        when(tax.scope()).thenReturn(scope);
        when(tax.module()).thenReturn(module);
        when(tax.parentReferenceId()).thenReturn(parentId);
        when(tax.scopeReferenceId()).thenReturn(scopeId);
        when(tax.rate()).thenReturn(new BigDecimal(rate));
        when(tax.treatment()).thenReturn(TaxTreatment.EXCLUSIVE);
        when(tax.appliesToFees()).thenReturn(false);
        when(tax.taxCode()).thenReturn("TEST_TAX_" + id);
        when(tax.name()).thenReturn("Test Tax");
        when(tax.priority()).thenReturn(1);
        when(tax.id()).thenReturn(id);

        return tax;
    }


    private Coupon createCoupon(
            String code,
            PromotionDiscountType discountType,
            String discountValue,
            String maximumDiscount,
            String minimumBookingAmount,
            PromotionStackingPolicy stackingPolicy
    ) {

        return Coupon.builder()
                .code(code)
                .name(code + " Coupon")
                .discountType(discountType)
                .discountValue(new BigDecimal(discountValue))
                .maximumDiscountAmount(
                        maximumDiscount == null
                                ? null
                                : new BigDecimal(maximumDiscount)
                )
                .minimumBookingAmount(new BigDecimal(minimumBookingAmount))
                .scope(PricingScope.GLOBAL)
                .module(null)
                .stackingPolicy(stackingPolicy)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(null)
                .usageLimit(100)
                .usedCount(0)
                .status(CouponStatus.ACTIVE)
                .build();
    }

    private void mockEligibleCoupon(Coupon coupon) {

        when(couponRepository.findEligibleCoupon(
                eq(coupon.getCode()),
                eq(CouponStatus.ACTIVE),
                eq(request.getCalculationDate()),
                eq(PricingScope.GLOBAL),
                eq(PricingScope.MODULE),
                eq(PricingScope.HOTEL),
                eq(PricingScope.ROOM_TYPE),
                eq(request.getModule()),
                eq(PricingModule.HOTEL),
                eq(request.getParentReferenceId()),
                eq(request.getReferenceId())
        )).thenReturn(Optional.of(coupon));
    }



}
