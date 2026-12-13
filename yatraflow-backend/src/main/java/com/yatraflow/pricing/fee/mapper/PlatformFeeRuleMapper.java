package com.yatraflow.pricing.fee.mapper;

import com.yatraflow.pricing.fee.dto.PlatformFeeRuleRequest;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.entity.PlatformFeeRule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface PlatformFeeRuleMapper {


    @Mapping(target = "id",ignore = true)
    @Mapping(target = "version",ignore = true)
    @Mapping(target = "createdAt",ignore = true)
    @Mapping(target = "updatedAt",ignore = true)
    PlatformFeeRule toEntity(PlatformFeeRuleRequest request);



    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version",ignore = true)
    @Mapping(target = "createdAt",ignore = true)
    @Mapping(target = "updatedAt",ignore = true)
    void updateEntityFromRequest(
            PlatformFeeRuleRequest request,
            @MappingTarget PlatformFeeRule entity
    );

    PlatformFeeRuleResponse toResponse(PlatformFeeRule entity);
}
