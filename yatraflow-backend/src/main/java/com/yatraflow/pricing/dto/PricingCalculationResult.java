package com.yatraflow.pricing.dto;

import com.yatraflow.pricing.enums.PricingModule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

public record PricingCalculationResult (

        PricingModule module,

        Long referenceId,

        Currency currency,

        LocalDate calculationDate,

        BigDecimal baseAmount,

        BigDecimal discountAmount,

        BigDecimal taxableAmount,

        BigDecimal taxAmount,

        BigDecimal feeAmount,

        BigDecimal payableAmount,

        List<PriceBreakdownItem> breakdown
){
}
