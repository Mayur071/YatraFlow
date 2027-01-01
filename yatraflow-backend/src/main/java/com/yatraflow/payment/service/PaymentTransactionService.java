
package com.yatraflow.payment.service;

import com.yatraflow.payment.entity.Payment;
import com.yatraflow.payment.enums.PaymentMethod;
import com.yatraflow.payment.gateway.PaymentProviderResult;

public interface PaymentTransactionService {

    Payment createPayment(
            String bookingReference,
            Long userId,
            String idempotencyKey,
            PaymentMethod paymentMethod
    );

    Payment completePaymentAttempt(
            Long paymentId,
            PaymentProviderResult providerResult
    );
}
