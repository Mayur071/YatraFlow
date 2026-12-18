
package com.yatraflow.pricing.dto;

import com.yatraflow.pricing.enums.PricingModule;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PricingCalculationRequest {

    @NotNull(message = "Pricing module is required")
    private PricingModule module;

    @NotNull(message = "Reference ID is required")
    @Positive(message = "Reference ID must be positive")
    private Long referenceId;

    /*
     * Required for hierarchical scopes such as ROOM_TYPE.
     * Identifies the parent entity, e.g. Hotel ID.
     */
    @Positive(message = "Parent reference ID must be positive")
    private Long parentReferenceId;

    @NotNull(message = "Base amount is required")
    @PositiveOrZero(message = "Base amount cannot be negative")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal baseAmount;

    /*
     * Optional coupon code.
     * Discount amount is always calculated and validated
     * internally by the backend.
     */
    @Size(max = 50, message = "Coupon code cannot exceed 50 characters")
    private String couponCode;

    private LocalDate calculationDate;

    @NotNull(message = "Currency is required")
    private Currency currency;
}
