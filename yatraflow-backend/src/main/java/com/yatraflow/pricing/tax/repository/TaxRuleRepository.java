
package com.yatraflow.pricing.tax.repository;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.entity.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TaxRuleRepository extends JpaRepository<TaxRule, Long> {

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

    /**
     * Check whether another rule with the same tax code
     * already exists for the same scope configuration.
     */

    @Query("""
        SELECT CASE WHEN COUNT(rule) > 0 THEN true ELSE false END
        FROM TaxRule rule
        WHERE LOWER(rule.taxCode) = LOWER(:taxCode) AND rule.active = true
          AND rule.scope = :scope
          AND (
                rule.module = :module
                OR (rule.module IS NULL AND :module IS NULL)
          )
          AND (
                rule.parentReferenceId = :parentReferenceId
                OR (rule.parentReferenceId IS NULL AND :parentReferenceId IS NULL)
          )
          AND (
                rule.scopeReferenceId = :scopeReferenceId
                OR (rule.scopeReferenceId IS NULL AND :scopeReferenceId IS NULL)
          )
          AND (:excludeId IS NULL OR rule.id <> :excludeId)
          AND (
                :effectiveTo IS NULL
                OR rule.effectiveFrom <= :effectiveTo
          )
          AND (
                rule.effectiveTo IS NULL
                OR rule.effectiveTo >= :effectiveFrom
          )
        """)
    boolean existsOverlappingRule(
            @Param("taxCode") String taxCode,
            @Param("scope") PricingScope scope,
            @Param("module") PricingModule module,
            @Param("parentReferenceId") Long parentReferenceId,
            @Param("scopeReferenceId") Long scopeReferenceId,
            @Param("effectiveFrom") LocalDate effectiveFrom,
            @Param("effectiveTo") LocalDate effectiveTo,
            @Param("excludeId") Long excludeId
    );

}
