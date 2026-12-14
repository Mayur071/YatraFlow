package com.yatraflow.pricing.fee.dto;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.enums.FeeType;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
public class PlatformFeeRuleRequest {


    @NotBlank(message = "Platform fee name is required")
    @Size(max = 100,message = "Platform fee name cannot exceed 100 characters")
    private String name;

    @NotBlank(message = "Fee code is required")
    @Size(max = 50, message = "Fee code cannot exceed 50 characters")
    private String feeCode;

    @NotNull(message = "Fee type is required")
    private FeeType feeType;

    @NotNull(message = "Fee amount is required")
    @DecimalMin(value = "0.01", message = "Fee amount must be greater than zero")
    @DecimalMax(value = "9999999999.99", message = "Fee amount exceeds the allowed limit")
    @Digits(integer = 10, fraction = 2, message = "Fee amount supports up to 2 decimal places")
    private BigDecimal amount;

    @NotNull(message = "Pricing scope is required")
    private PricingScope scope;

    private PricingModule module;

    private Long parentReferenceId;

    private Long scopeReferenceId;

    @NotNull(message = "Effective start date is required")
    @FutureOrPresent(message = "Effective start date cannot be in the past")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotNull(message = "Active status is required")
    private Boolean active = true;

    @NotNull(message = "Priority is required")
    @Min(value = 0, message = "Priority cannot be negative")
    private Integer priority = 0;
}
