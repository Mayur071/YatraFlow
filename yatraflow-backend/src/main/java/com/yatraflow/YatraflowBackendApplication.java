package com.yatraflow;

import com.yatraflow.payment.gateway.fake.FakePaymentProviderProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableRetry
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableCaching
@EnableScheduling
@EnableConfigurationProperties(
		FakePaymentProviderProperties.class
)
public class YatraflowBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(YatraflowBackendApplication.class, args);
	}

}
