
package com.yatraflow.payment.gateway;

import com.yatraflow.payment.enums.PaymentMethod;

import java.math.BigDecimal;

public interface PaymentProvider {

    boolean supports(PaymentMethod paymentMethod);

    PaymentProviderResult processPayment(
            PaymentProviderRequest request
    );
}
