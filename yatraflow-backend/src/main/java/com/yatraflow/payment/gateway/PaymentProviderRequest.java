
package com.yatraflow.payment.gateway;

import com.yatraflow.payment.enums.PaymentMethod;

import java.math.BigDecimal;

public record PaymentProviderRequest(
        Long paymentId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        String idempotencyKey
) {
}
