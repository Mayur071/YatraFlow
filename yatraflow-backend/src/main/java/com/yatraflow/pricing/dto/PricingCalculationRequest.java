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
     * Required for hierarchical scopes such as ROOM_TYPE,
     * where referenceId identifies the room type and
     * parentReferenceId identifies its hotel.
     */
    @Positive(message = "Parent reference ID must be positive")
    private Long parentReferenceId;

    @NotNull(message = "Base amount is required")
    @PositiveOrZero(message = "Base amount cannot be negative")
    private BigDecimal baseAmount;

    /*
     * Discount must be calculated and validated by the
     * backend module/discount service, never trusted from UI.
     */
    @NotNull(message = "Discount amount is required")
    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal discountAmount;

    private LocalDate calculationDate;

    @NotNull(message = "Currency is required")
    private Currency currency;

}
