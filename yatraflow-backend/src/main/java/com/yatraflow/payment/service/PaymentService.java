package com.yatraflow.payment.service;

import com.yatraflow.payment.dto.request.InitiatePaymentRequest;
import com.yatraflow.payment.dto.response.PaymentResponse;

public interface PaymentService {

    PaymentResponse initiatePayment(InitiatePaymentRequest request);

    PaymentResponse getPaymentStatus(Long paymentId);
}
