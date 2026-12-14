package com.yatraflow.pricing.fee.repository;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.entity.PlatformFeeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PlatformFeeRuleRepository  extends JpaRepository<PlatformFeeRule, Long> {


    /**
     * Fetch all active platform fee rules applicable on a given date.
     * Module and scope matching will be handled by the pricing service.
     */
    @Query("""
            SELECT rule
            FROM PlatformFeeRule rule
            WHERE rule.active = true
              AND rule.effectiveFrom <= :date
              AND (
                    rule.effectiveTo IS NULL
                    OR rule.effectiveTo >= :date
              )
            ORDER BY rule.priority DESC, rule.id ASC
            """)
    List<PlatformFeeRule> findActiveRulesForDate(
            @Param("date") LocalDate date
    );

    /**
     * Find rules by fee code and scope.
     */
    List<PlatformFeeRule> findByFeeCodeIgnoreCaseAndScope(
            String feeCode,
            PricingScope scope
    );

    /**
     * Find rules for a specific module and scope.
     */
    List<PlatformFeeRule> findByModuleAndScope(
            PricingModule module,
            PricingScope scope
    );

    /**
     * Check whether an active rule with the same configuration
     * already exists for an overlapping effective period.
     */
    @Query("""
            SELECT COUNT(rule) > 0
            FROM PlatformFeeRule rule
            WHERE rule.active = true
              AND LOWER(rule.feeCode) = LOWER(:feeCode)
              AND rule.scope = :scope
              AND (
                    rule.module = :module
                    OR (rule.module IS NULL AND :module IS NULL)
              )
              AND (
                    rule.parentReferenceId = :parentId
                    OR (rule.parentReferenceId IS NULL AND :parentId IS NULL)
              )
              AND (
                    rule.scopeReferenceId = :scopeId
                    OR (rule.scopeReferenceId IS NULL AND :scopeId IS NULL)
              )
              AND (:excludeId IS NULL OR rule.id <> :excludeId)
              AND (:endDate IS NULL OR rule.effectiveFrom <= :endDate)
              AND (rule.effectiveTo IS NULL OR rule.effectiveTo >= :startDate)
            """)
    boolean existsOverlappingRule(
            @Param("feeCode") String feeCode,
            @Param("scope") PricingScope scope,
            @Param("module") PricingModule module,
            @Param("parentId") Long parentId,
            @Param("scopeId") Long scopeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("excludeId") Long excludeId
    );
}
