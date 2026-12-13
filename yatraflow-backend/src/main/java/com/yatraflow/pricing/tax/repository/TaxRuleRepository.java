
package com.yatraflow.pricing.tax.repository;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.entity.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TaxRuleRepository extends JpaRepository<TaxRule, Long>, TaxRuleRepositoryCustom {

    /**
     * Fetch all active tax rules applicable on a given date.
     *
     * Scope and module matching will be handled by the pricing service.
     */
    @Query("""
            SELECT rule
            FROM TaxRule rule
            WHERE rule.active = true
              AND rule.effectiveFrom <= :date
              AND (
                    rule.effectiveTo IS NULL
                    OR rule.effectiveTo >= :date
              )
            ORDER BY rule.priority DESC
            """)
    List<TaxRule> findActiveRulesForDate(
            @Param("date") LocalDate date
    );

    /**
     * Find rules belonging to a particular tax code and scope.
     */
    List<TaxRule> findByTaxCodeIgnoreCaseAndScope(
            String taxCode,
            PricingScope scope
    );

    /**
     * Find rules for a specific module and scope.
     */
    List<TaxRule> findByModuleAndScope(
            PricingModule module,
            PricingScope scope
    );

    /**
     * Find rules targeting a specific scope reference.
     */
    List<TaxRule> findByScopeAndModuleAndParentReferenceIdAndScopeReferenceId(
            PricingScope scope,
            PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId
    );



}
