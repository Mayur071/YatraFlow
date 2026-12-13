
package com.yatraflow.pricing.tax.repository;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.entity.TaxRule;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TaxRuleRepositoryImpl
        implements TaxRuleRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public boolean existsOverlappingRule(
            String taxCode,
            PricingScope scope,
            PricingModule module,
            Long parentReferenceId,
            Long scopeReferenceId,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            Long excludeId
    ) {

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Long> query =
                cb.createQuery(Long.class);

        Root<TaxRule> rule =
                query.from(TaxRule.class);

        List<Predicate> predicates =
                new ArrayList<>();

        predicates.add(
                cb.equal(
                        cb.lower(rule.get("taxCode")),
                        taxCode.toLowerCase(java.util.Locale.ROOT)
                )
        );

        predicates.add(
                cb.isTrue(rule.get("active"))
        );

        predicates.add(
                cb.equal(rule.get("scope"), scope)
        );

        // Nullable module
        if (module == null) {
            predicates.add(
                    cb.isNull(rule.get("module"))
            );
        } else {
            predicates.add(
                    cb.equal(rule.get("module"), module)
            );
        }

        // Nullable parent reference
        if (parentReferenceId == null) {
            predicates.add(
                    cb.isNull(rule.get("parentReferenceId"))
            );
        } else {
            predicates.add(
                    cb.equal(
                            rule.get("parentReferenceId"),
                            parentReferenceId
                    )
            );
        }

        // Nullable scope reference
        if (scopeReferenceId == null) {
            predicates.add(
                    cb.isNull(rule.get("scopeReferenceId"))
            );
        } else {
            predicates.add(
                    cb.equal(
                            rule.get("scopeReferenceId"),
                            scopeReferenceId
                    )
            );
        }

        // Exclude current rule during update
        if (excludeId != null) {
            predicates.add(
                    cb.notEqual(rule.get("id"), excludeId)
            );
        }

        // Effective date overlap validation
        if (effectiveTo != null) {
            predicates.add(
                    cb.lessThanOrEqualTo(
                            rule.get("effectiveFrom"),
                            effectiveTo
                    )
            );
        }

        predicates.add(
                cb.or(
                        cb.isNull(rule.get("effectiveTo")),
                        cb.greaterThanOrEqualTo(
                                rule.get("effectiveTo"),
                                effectiveFrom
                        )
                )
        );

        query.select(cb.count(rule))
                .where(predicates.toArray(new Predicate[0]));

        Long count = entityManager
                .createQuery(query)
                .getSingleResult();

        return count > 0;
    }
}
