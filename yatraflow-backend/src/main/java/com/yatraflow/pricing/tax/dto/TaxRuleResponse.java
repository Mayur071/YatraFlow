package com.yatraflow.pricing.tax.dto;

import  com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.enums.TaxTreatment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TaxRuleResponse(

        Long id,

        String name,

        String taxCode,

        PricingScope scope,

        PricingModule module,

        Long parentReferenceId,

        Long scopeReferenceId,

        BigDecimal rate,

        TaxTreatment treatment,

        Boolean appliesToFees,

        LocalDate effectiveFrom,

        LocalDate effectiveTo,

        Boolean active,

        Integer priority,

        Long version,

        Instant createdAt,

        Instant updatedAt


) {
}
