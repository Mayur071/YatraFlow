
package com.yatraflow.pricing.tax.service;

import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface TaxRuleService {

    /**
     * Creates a new tax rule after validating its scope,
     * references and effective date configuration.
     */
    TaxRuleResponse createTaxRule(TaxRuleRequest request);

    /**
     * Updates an existing tax rule.
     */
    TaxRuleResponse updateTaxRule(Long taxRuleId, TaxRuleRequest request);

    /**
     * Retrieves a tax rule by its ID.
     */
    TaxRuleResponse getTaxRuleById(Long taxRuleId);

    /**
     * Retrieves all configured tax rules.
     */
    Page<TaxRuleResponse> getAllTaxRules(Pageable pageable);

    /**
     * Deactivates a tax rule without permanently deleting it.
     */
    void deactivateTaxRule(Long taxRuleId);

    List<TaxRuleResponse> getActiveTaxRules(LocalDate date);
}
