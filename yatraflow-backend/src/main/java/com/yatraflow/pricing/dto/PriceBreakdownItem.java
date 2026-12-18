package com.yatraflow.pricing.dto;

import com.yatraflow.pricing.enums.PricingComponentType;
import com.yatraflow.pricing.tax.enums.TaxTreatment;

import java.math.BigDecimal;

public record PriceBreakdownItem(

        PricingComponentType componentType,

        String code,

        String name,

        BigDecimal calculationBase,

        BigDecimal rate,

        BigDecimal amount,

        TaxTreatment taxTreatment,

        boolean includedInBasePrice
) {
}
