
package com.yatraflow.payment.dto.request;

import com.yatraflow.payment.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InitiatePaymentRequest {

    @NotBlank(message = "Booking reference is required.")
    @Size(max = 40, message = "Invalid booking reference.")
    private String bookingReference;

    @NotNull(message = "Payment method is required.")
    private PaymentMethod paymentMethod;

    @NotBlank(message = "Idempotency key is required.")
    @Size(
            min = 36,
            max = 36,
            message = "Invalid idempotency key."
    )
    private String idempotencyKey;
}
