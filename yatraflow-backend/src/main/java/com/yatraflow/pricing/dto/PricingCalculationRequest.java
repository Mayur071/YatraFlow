package com.yatraflow.pricing.dto;

import com.yatraflow.pricing.enums.PricingModule;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.Currency;

public class PricingCalculationRequest {

    @NotNull(message = "Pricing module is required")
    private PricingModule module;

    @NotNull(message = "Reference ID is required")
    @Positive(message = "Reference ID must be positive")
    private Long referenceId;

    @NotNull(message = "Base amount is required")
    @PositiveOrZero(message = "Base amount cannot be negative")
    private BigDecimal baseAmount;

    @NotNull(message = "Currency is required")
    private Currency currency;

}
