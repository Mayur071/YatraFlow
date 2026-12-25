
package com.yatraflow.pricing.engine;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.offer.promotion.service.AutomaticPromotionRuleService;
import com.yatraflow.pricing.dto.PriceBreakdownItem;
import com.yatraflow.pricing.dto.PricingCalculationRequest;
import com.yatraflow.pricing.dto.PricingCalculationResult;
import com.yatraflow.pricing.enums.PricingComponentType;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.enums.FeeType;
import com.yatraflow.pricing.fee.service.PlatformFeeRuleService;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import com.yatraflow.pricing.tax.service.TaxRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PricingEngineImpl implements PricingEngine {

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100");

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private final PlatformFeeRuleService platformFeeRuleService;
    private final TaxRuleService taxRuleService;
    private final AutomaticPromotionRuleService promotionRuleService;

    @Override
    public PricingCalculationResult calculate(
            PricingCalculationRequest request
    ) {

        validateRequest(request);

        LocalDate calculationDate = request.getCalculationDate() != null
                ? request.getCalculationDate()
                : LocalDate.now();

        int scale = Math.max(
                request.getCurrency().getDefaultFractionDigits(),
                2
        );

        BigDecimal baseAmount = money(request.getBaseAmount(), scale);

        List<PriceBreakdownItem> breakdown = new ArrayList<>();

        breakdown.add(new PriceBreakdownItem(
                PricingComponentType.BASE_AMOUNT,
                "BASE_AMOUNT",
                "Base Amount",
                baseAmount,
                null,
                baseAmount,
                null,
                false
        ));

        // 1. Automatic promotions
        List<AutomaticPromotionRuleResponse> promotions =
                promotionRuleService.getActivePromotions(calculationDate);

        BigDecimal discountAmount = calculateDiscount(
                request,
                promotions,
                baseAmount,
                calculationDate,
                scale,
                breakdown
        );

        BigDecimal discountedAmount =
                money(baseAmount.subtract(discountAmount), scale);

        // 2. Platform fees
        List<PlatformFeeRuleResponse> feeRules =
                platformFeeRuleService.getActiveFeeRules(calculationDate);

        BigDecimal feeAmount = calculateFees(
                request,
                feeRules,
                discountedAmount,
                scale,
                breakdown
        );

        // 3. Taxes
        List<TaxRuleResponse> taxRules =
                taxRuleService.getActiveTaxRules(calculationDate);

        TaxCalculation taxCalculation = calculateTaxes(
                request,
                taxRules,
                discountedAmount,
                feeAmount,
                scale,
                breakdown
        );

        BigDecimal payableAmount = money(
                discountedAmount
                        .add(feeAmount)
                        .add(taxCalculation.exclusiveTaxAmount()),
                scale
        );

        return new PricingCalculationResult(
                request.getModule(),
                request.getReferenceId(),
                request.getCurrency(),
                calculationDate,
                baseAmount,
                discountAmount,
                taxCalculation.taxableAmount(),
                taxCalculation.totalTaxAmount(),
                feeAmount,
                payableAmount,
                List.copyOf(breakdown)
        );
    }

    private BigDecimal calculateDiscount(
            PricingCalculationRequest request,
            List<AutomaticPromotionRuleResponse> promotions,
            BigDecimal baseAmount,
            LocalDate date,
            int scale,
            List<PriceBreakdownItem> breakdown
    ) {

        if (promotions == null || promotions.isEmpty()) {
            return ZERO;
        }

        List<AutomaticPromotionRuleResponse> eligible =
                promotions.stream()
                        .filter(p -> isApplicable(
                                p.scope(),
                                p.module(),
                                p.parentReferenceId(),
                                p.scopeReferenceId(),
                                request
                        ))
                        .filter(p -> !date.isBefore(p.effectiveFrom()))
                        .filter(p -> p.effectiveTo() == null
                                || !date.isAfter(p.effectiveTo()))
                        .filter(p -> baseAmount.compareTo(
                                p.minimumBookingAmount()) > 0)
                        .sorted(
                                Comparator.comparing(
                                        AutomaticPromotionRuleResponse::priority,
                                        Comparator.nullsLast(
                                                Comparator.reverseOrder()
                                        )
                                ).thenComparing(
                                        AutomaticPromotionRuleResponse::id
                                )
                        )
                        .toList();

        if (eligible.isEmpty()) {
            return ZERO;
        }

        // An exclusive promotion cannot be combined with other promotions.
        // Priority determines which eligible promotion is considered first.
        if (eligible.get(0).stackingPolicy()
                == PromotionStackingPolicy.EXCLUSIVE) {
            eligible = List.of(eligible.get(0));
        } else {
            eligible = eligible.stream()
                    .filter(p -> p.stackingPolicy()
                            == PromotionStackingPolicy.STACKABLE)
                    .toList();
        }

        BigDecimal remainingAmount = baseAmount;
        BigDecimal totalDiscount = ZERO;

        for (AutomaticPromotionRuleResponse promotion : eligible) {

            if (remainingAmount.compareTo(ZERO) <= 0) {
                break;
            }

            BigDecimal discount;

            if (promotion.discountType()
                    == PromotionDiscountType.FIXED) {

                discount = promotion.discountValue();

            } else {

                discount = remainingAmount
                        .multiply(promotion.discountValue())
                        .divide(ONE_HUNDRED, scale + 4,
                                RoundingMode.HALF_UP);
            }

            if (promotion.maximumDiscountAmount() != null) {
                discount = discount.min(
                        promotion.maximumDiscountAmount()
                );
            }

            discount = money(
                    discount.min(remainingAmount),
                    scale
            );

            if (discount.compareTo(ZERO) <= 0) {
                continue;
            }

            breakdown.add(new PriceBreakdownItem(
                    PricingComponentType.DISCOUNT,
                    promotion.promotionCode(),
                    promotion.name(),
                    remainingAmount,
                    promotion.discountValue(),
                    discount,
                    null,
                    false
            ));

            totalDiscount = totalDiscount.add(discount);
            remainingAmount = remainingAmount.subtract(discount);
        }

        return money(totalDiscount, scale);
    }

    private BigDecimal calculateFees(
            PricingCalculationRequest request,
            List<PlatformFeeRuleResponse> rules,
            BigDecimal discountedAmount,
            int scale,
            List<PriceBreakdownItem> breakdown
    ) {

        if (rules == null || rules.isEmpty()) {
            return ZERO;
        }

        BigDecimal totalFee = ZERO;

        List<PlatformFeeRuleResponse> applicableRules =
                rules.stream()
                        .filter(rule -> isApplicable(
                                rule.scope(),
                                rule.module(),
                                rule.parentReferenceId(),
                                rule.scopeReferenceId(),
                                request
                        ))
                        .sorted(
                                Comparator.comparing(
                                        PlatformFeeRuleResponse::priority,
                                        Comparator.nullsLast(
                                                Comparator.reverseOrder()
                                        )
                                ).thenComparing(
                                        PlatformFeeRuleResponse::id
                                )
                        )
                        .toList();

        for (PlatformFeeRuleResponse rule : applicableRules) {

            BigDecimal fee;

            if (rule.feeType() == FeeType.FIXED) {
                fee = rule.amount();
            } else {
                fee = discountedAmount
                        .multiply(rule.amount())
                        .divide(ONE_HUNDRED, scale + 4,
                                RoundingMode.HALF_UP);
            }

            fee = money(fee, scale);

            if (fee.compareTo(ZERO) <= 0) {
                continue;
            }

            breakdown.add(new PriceBreakdownItem(
                    PricingComponentType.PLATFORM_FEE,
                    rule.feeCode(),
                    rule.name(),
                    rule.feeType() == FeeType.FIXED
                            ? null : discountedAmount,
                    rule.amount(),
                    fee,
                    null,
                    false
            ));

            totalFee = totalFee.add(fee);
        }

        return money(totalFee, scale);
    }

    private TaxCalculation calculateTaxes(
            PricingCalculationRequest request,
            List<TaxRuleResponse> rules,
            BigDecimal discountedAmount,
            BigDecimal feeAmount,
            int scale,
            List<PriceBreakdownItem> breakdown
    ) {

        if (rules == null || rules.isEmpty()) {
            return new TaxCalculation(
                    discountedAmount.add(feeAmount),
                    ZERO,
                    ZERO
            );
        }

        BigDecimal totalTax = ZERO;
        BigDecimal exclusiveTax = ZERO;

        List<TaxRuleResponse> applicableRules =
                rules.stream()
                        .filter(rule -> isApplicable(
                                rule.scope(),
                                rule.module(),
                                rule.parentReferenceId(),
                                rule.scopeReferenceId(),
                                request
                        ))
                        .sorted(
                                Comparator.comparing(
                                        TaxRuleResponse::priority,
                                        Comparator.nullsLast(
                                                Comparator.reverseOrder()
                                        )
                                ).thenComparing(
                                        TaxRuleResponse::id
                                )
                        )
                        .toList();

        for (TaxRuleResponse rule : applicableRules) {

            BigDecimal taxBase = discountedAmount;

            if (Boolean.TRUE.equals(rule.appliesToFees())) {
                taxBase = taxBase.add(feeAmount);
            }

            BigDecimal tax;

            if (rule.treatment() == TaxTreatment.INCLUSIVE) {

                // Extract tax already included in the taxable amount.
                tax = taxBase
                        .multiply(rule.rate())
                        .divide(
                                ONE_HUNDRED.add(rule.rate()),
                                scale + 4,
                                RoundingMode.HALF_UP
                        );

            } else {

                // Exclusive tax is added to the payable amount.
                tax = taxBase
                        .multiply(rule.rate())
                        .divide(
                                ONE_HUNDRED,
                                scale + 4,
                                RoundingMode.HALF_UP
                        );

                exclusiveTax = exclusiveTax.add(tax);
            }

            tax = money(tax, scale);

            if (tax.compareTo(ZERO) <= 0) {
                continue;
            }

            breakdown.add(new PriceBreakdownItem(
                    PricingComponentType.TAX,
                    rule.taxCode(),
                    rule.name(),
                    taxBase,
                    rule.rate(),
                    tax,
                    rule.treatment(),
                    rule.treatment() == TaxTreatment.INCLUSIVE
            ));

            totalTax = totalTax.add(tax);
        }

        return new TaxCalculation(
                discountedAmount.add(feeAmount),
                money(totalTax, scale),
                money(exclusiveTax, scale)
        );
    }

    private boolean isApplicable(
            PricingScope scope,
            com.yatraflow.pricing.enums.PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId,
            PricingCalculationRequest request
    ) {

        if (scope == PricingScope.GLOBAL) {
            return true;
        }

        if (scope == PricingScope.MODULE) {
            return module == request.getModule();
        }

        if (module != request.getModule()) {
            return false;
        }

        if (scopeReferenceId == null
                || !scopeReferenceId.equals(request.getReferenceId())) {
            return false;
        }

        return parentReferenceId == null
                || parentReferenceId.equals(
                request.getParentReferenceId()
        );
    }

    private void validateRequest(PricingCalculationRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Pricing calculation request is required."
            );
        }

        if (request.getModule() == null
                || request.getReferenceId() == null
                || request.getReferenceId() <= 0
                || request.getBaseAmount() == null
                || request.getBaseAmount().compareTo(ZERO) < 0
                || request.getCurrency() == null) {

            throw new BusinessException(
                    "Invalid pricing calculation request."
            );
        }

        if (request.getParentReferenceId() != null
                && request.getParentReferenceId() <= 0) {
            throw new BusinessException(
                    "Parent reference ID must be positive."
            );
        }

        if (request.getCouponCode() != null
                && !request.getCouponCode().isBlank()) {
            throw new BusinessException(
                    "Coupon processing is not available yet."
            );
        }
    }

    private BigDecimal money(BigDecimal amount, int scale) {
        return amount.setScale(scale, RoundingMode.HALF_UP);
    }

    private record TaxCalculation(
            BigDecimal taxableAmount,
            BigDecimal totalTaxAmount,
            BigDecimal exclusiveTaxAmount
    ) {
    }
}
