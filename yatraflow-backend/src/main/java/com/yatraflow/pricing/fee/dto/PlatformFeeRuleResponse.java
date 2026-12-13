package com.yatraflow.pricing.fee.dto;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.enums.FeeType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PlatformFeeRuleResponse(

        Long id,

        String name,

        String feeCode,

        FeeType feeType,

        BigDecimal amount,

        PricingScope scope,

        PricingModule module,

        Long parentReferenceId,

        Long scopeReferenceId,

        LocalDate effectiveFrom,

        LocalDate effectiveTo,

        Boolean active,

        Integer priority,

        Long version,

        Instant createdAt,

        Instant updatedAt
) {
}
