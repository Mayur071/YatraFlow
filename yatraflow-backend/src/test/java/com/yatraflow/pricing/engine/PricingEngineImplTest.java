package com.yatraflow.pricing.engine;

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
    void calculate_shouldApplyFixedAutomaticPromotion() {

        var promotion = new AutomaticPromotionRuleResponse(
                1L,
                "Summer Sale",
                "SUMMER100",
                PromotionDiscountType.FIXED,
                new BigDecimal("100"),
                null,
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
                result.discountAmount().compareTo(new BigDecimal("100.00"))
        );

        assertEquals(
                0,
                result.payableAmount().compareTo(new BigDecimal("900.00"))
        );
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
                null,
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


}
