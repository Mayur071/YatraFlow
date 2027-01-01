package com.yatraflow.payment.dto.internal;

import com.yatraflow.payment.entity.Payment;

public record PaymentInitiationResult(
        Payment payment, boolean created
) {
}
