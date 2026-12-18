package com.yatraflow.offer.promotion.repository;

import com.yatraflow.offer.promotion.entity.AutomaticPromotionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AutomaticPromotionRuleRepository  extends JpaRepository<AutomaticPromotionRule, Long> {


    Optional<AutomaticPromotionRule> findByPromotionCodeIgnoreCase(String promotionCode);


    boolean existsByPromotionCodeIgnoreCase(String promotionCode);

    @Query("""
             SELECT p 
             FROM AutomaticPromotionRule p
             WHERE p.active = true
                AND p.effectiveFrom <= :date
                AND (p.effectiveTo IS NULL OR p.effectiveTo >= :date) 
               ORDER BY p.priority DESC
               """)
    List<AutomaticPromotionRule> findActivePromotions(@Param("date")LocalDate date);
}
