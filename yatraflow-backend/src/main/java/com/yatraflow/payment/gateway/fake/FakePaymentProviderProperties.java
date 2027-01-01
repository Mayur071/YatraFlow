
package com.yatraflow.payment.gateway.fake;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "yatraflow.payment.fake")
public class FakePaymentProviderProperties {

    private boolean enabled = false;

    @Min(0)
    @Max(100)
    private int successRate = 90;

    @Min(0)
    private long processingDelayMillis = 300;

    @NotNull
    private String referencePrefix = "FAKE";
}
