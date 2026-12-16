
package com.yatraflow.pricing.tax.dto;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class TaxRuleRequest {

    @NotBlank(message = "Tax rule name is required")
    @Size(max = 100, message = "Tax rule name cannot exceed 100 characters")
    private String name;

    @NotBlank(message = "Tax code is required")
    @Size(max = 50, message = "Tax code cannot exceed 50 characters")
    private String taxCode;

    @NotNull(message = "Pricing scope is required")
    private PricingScope scope;

    private PricingModule module;

    private Long parentReferenceId;

    private Long scopeReferenceId;

    @NotNull(message = "Tax rate is required")
    @DecimalMin(value = "0.00", message = "Tax rate cannot be negative")
    @DecimalMax(value = "100.00", message = "Tax rate cannot exceed 100%")
    @Digits(integer = 3, fraction = 2, message = "Tax rate supports up to 2 decimal places")
    private BigDecimal rate;

    @NotNull(message = "Tax treatment is required")
    private TaxTreatment treatment;

    @NotNull(message = "Effective start date is required")
    @FutureOrPresent(message = "Effective start date cannot be in the past")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotNull(message = "Active status is required")
    private Boolean active = true;

    @NotNull(message = "Priority is required")
    @Min(value = 0, message = "Priority cannot be negative")
    private Integer priority = 0;

    @NotNull(message = "Tax applicability on platform fees is required")
    private Boolean appliesToFees = false;
}
