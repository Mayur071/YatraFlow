
package com.yatraflow.offer.promotion.mapper;

import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.entity.AutomaticPromotionRule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AutomaticPromotionRuleMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    AutomaticPromotionRule toEntity(AutomaticPromotionRuleRequest request);

    AutomaticPromotionRuleResponse toResponse(AutomaticPromotionRule entity);
}
