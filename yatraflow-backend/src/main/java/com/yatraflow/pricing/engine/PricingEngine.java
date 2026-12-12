package com.yatraflow.pricing.engine;

import com.yatraflow.pricing.dto.PricingCalculationRequest;
import com.yatraflow.pricing.dto.PricingCalculationResult;

public interface PricingEngine {

    PricingCalculationResult calculate(PricingCalculationRequest request);
}
