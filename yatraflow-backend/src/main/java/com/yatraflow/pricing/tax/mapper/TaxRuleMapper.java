
package com.yatraflow.pricing.tax.mapper;

import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.entity.TaxRule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface TaxRuleMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    TaxRule toEntity(TaxRuleRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(
            TaxRuleRequest request,
            @MappingTarget TaxRule taxRule
    );

    TaxRuleResponse toResponse(TaxRule taxRule);
}
