package org.efrenjm.investingtracker.infrastructure.security;

import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HmacVerificationCodeHasherAdapterTest {

	@Test
	void hashesDeterministicallyAndDiffersAcrossSecrets() {
		AppProperties propsA = new AppProperties(
				"http://localhost:8080",
				new AppProperties.JwtProperties("secret-key-a-for-testing-hmac-otp-hashing-32-bytes", 60_000L),
				new AppProperties.CookieProperties(false, "Lax")
		);
		AppProperties propsB = new AppProperties(
				"http://localhost:8080",
				new AppProperties.JwtProperties("secret-key-b-for-testing-hmac-otp-hashing-32-bytes", 60_000L),
				new AppProperties.CookieProperties(false, "Lax")
		);

		HmacVerificationCodeHasherAdapter hasherA = new HmacVerificationCodeHasherAdapter(propsA);
		HmacVerificationCodeHasherAdapter hasherB = new HmacVerificationCodeHasherAdapter(propsB);

		String hash1 = hasherA.hash("ABC123");
		String hash2 = hasherA.hash("ABC123");
		String hashOtherSecret = hasherB.hash("ABC123");

		assertEquals(hash1, hash2);
		assertNotEquals("ABC123", hash1);
		assertNotEquals(hash1, hashOtherSecret);
	}
}
