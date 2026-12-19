package com.yatraflow.offer.promotion.service;

import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AutomaticPromotionRuleService {

    AutomaticPromotionRuleResponse createPromotion(AutomaticPromotionRuleRequest request);

    AutomaticPromotionRuleResponse updatePromotion(Long promotionId, AutomaticPromotionRuleRequest request);

    AutomaticPromotionRuleResponse getPromotionById(Long promotionId);

    Page<AutomaticPromotionRuleResponse> getAllPromotions(Pageable pageable);

    List<AutomaticPromotionRuleResponse> getActivePromotions(LocalDate date);

    void deactivatePromotion(Long promotionId);

    void activatePromotion(Long promotionId);
}
