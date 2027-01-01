
package com.yatraflow.payment.gateway;

public record PaymentProviderResult(

        boolean successful,
        String providerReference,
        String failureReason
) {

    public PaymentProviderResult {
        if (providerReference == null
                || providerReference.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider reference is required."
            );
        }

        if (successful && failureReason != null) {
            throw new IllegalArgumentException(
                    "Successful payment cannot contain a failure reason."
            );
        }

        if (!successful
                && (failureReason == null
                || failureReason.isBlank())) {
            throw new IllegalArgumentException(
                    "Failure reason is required for unsuccessful payment."
            );
        }
    }
}
