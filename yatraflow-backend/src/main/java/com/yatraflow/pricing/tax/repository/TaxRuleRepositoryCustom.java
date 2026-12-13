
package com.yatraflow.pricing.tax.repository;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import java.time.LocalDate;

public interface TaxRuleRepositoryCustom {

    boolean existsOverlappingRule(
            String taxCode,
            PricingScope scope,
            PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            Long excludeId
    );
}
