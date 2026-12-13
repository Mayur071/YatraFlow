package com.yatraflow.pricing.fee.service;


import com.yatraflow.pricing.fee.dto.PlatformFeeRuleRequest;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface PlatformFeeRuleService {

    PlatformFeeRuleResponse createFeeRule(PlatformFeeRuleRequest request);

    PlatformFeeRuleResponse updateFeeRule(Long feeRuleId, PlatformFeeRuleRequest request);

    PlatformFeeRuleResponse getFeeRuleById(Long feeRuleId);

    Page<PlatformFeeRuleResponse> getAllFeeRules(Pageable pageable);

    List<PlatformFeeRuleResponse> getActiveFeeRules(LocalDate date);

    void deactivateFeeRule(Long feeRuleId);
}
