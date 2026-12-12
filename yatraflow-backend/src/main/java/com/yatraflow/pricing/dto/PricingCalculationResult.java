package com.yatraflow.pricing.dto;

import com.yatraflow.pricing.enums.PricingModule;

import java.math.BigDecimal;
import java.util.Currency;

public record PricingCalculationResult (

        PricingModule module,

        Long referenceId,

        Currency currency,

        BigDecimal baseAmount,

        BigDecimal discountAmount,

        BigDecimal taxAmount,

        BigDecimal feeAmount,

        BigDecimal payableAmount
){
}
