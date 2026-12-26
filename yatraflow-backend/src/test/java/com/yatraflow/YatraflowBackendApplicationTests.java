package com.yatraflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"cloudinary.cloud-name=test-cloud",
		"cloudinary.api-key=test-api-key",
		"cloudinary.api-secret=test-api-secret",
		"app.email-verification.otp-hmac-secret=test-only-secret-key-for-unit-tests"
})
class YatraflowBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
