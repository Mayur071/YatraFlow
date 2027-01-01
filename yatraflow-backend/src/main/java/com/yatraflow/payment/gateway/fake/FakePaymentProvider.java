package com.yatraflow.payment.gateway.fake;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.payment.enums.PaymentMethod;
import com.yatraflow.payment.gateway.PaymentProvider;
import com.yatraflow.payment.gateway.PaymentProviderRequest;
import com.yatraflow.payment.gateway.PaymentProviderResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.LockSupport;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "yatraflow.payment.fake",
        name = "enabled",
        havingValue = "true"
)
public class FakePaymentProvider implements PaymentProvider {


    private static final Set<PaymentMethod> SUPPORTED_METHODS =
            Set.of(
                    PaymentMethod.CARD,
                    PaymentMethod.UPI,
                    PaymentMethod.NET_BANKING
            );

    private final FakePaymentProviderProperties properties;

    @Override
    public boolean supports(PaymentMethod paymentMethod) {
        return paymentMethod != null && SUPPORTED_METHODS.contains(paymentMethod);
    }

    @Override
    public PaymentProviderResult processPayment(PaymentProviderRequest request) {


        validateRequest(request);

        if (!properties.isEnabled()) {
            throw new BusinessException(
                    "Fake payment provider is disabled."
            );
        }

        simulateProcessingDelay();

        boolean successful =
                ThreadLocalRandom.current().nextInt(100)
                        < properties.getSuccessRate();

        String providerReference =
                properties.getReferencePrefix()
                        + "-"
                        + UUID.randomUUID();

        if (successful) {

            log.info(
                    "Fake payment processed successfully. paymentId={}, providerReference={}",
                    request.paymentId(),
                    providerReference
            );

            return new PaymentProviderResult(
                    true,
                    providerReference,
                    null
            );
        }

        log.info(
                "Fake payment declined. paymentId={}, providerReference={}",
                request.paymentId(),
                providerReference
        );

        return new PaymentProviderResult(
                false,
                providerReference,
                "Simulated payment decline."
        );
    }

    private void validateRequest(PaymentProviderRequest request) {

        if (request == null
                || request.paymentId() == null
                || request.amount() == null
                || request.amount().signum() <= 0
                || request.currency() == null
                || request.idempotencyKey() == null
                || request.idempotencyKey().isBlank()
                || !supports(request.paymentMethod())
        ) {
            throw new IllegalArgumentException("Invalid fake payment request.");
        }
    }

    private void simulateProcessingDelay() {

        long delay = properties.getProcessingDelayMillis();

        if(delay > 0) {
            LockSupport.parkNanos(delay * 1_000_000L);

            if(Thread.currentThread().isInterrupted()) {
                throw new IllegalArgumentException("Payment processing was interrupted");
            }
        }
    }
}
