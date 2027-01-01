
package com.yatraflow.payment.dto.response;

import com.yatraflow.payment.enums.PaymentMethod;
import com.yatraflow.payment.enums.PaymentPurpose;
import com.yatraflow.payment.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long paymentId,
        String bookingReference,
        PaymentPurpose purpose,
        PaymentMethod paymentMethod,
        BigDecimal amount,
        String currency,
        PaymentStatus paymentStatus,
        Instant createdAt,
        Instant paidAt
) {
}
