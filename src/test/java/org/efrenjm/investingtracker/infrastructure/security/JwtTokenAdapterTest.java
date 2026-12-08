package org.efrenjm.investingtracker.infrastructure.security;

import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenAdapterTest {
	private static final String TEST_SECRET = "test-secret-key-for-investing-tracker-at-least-32-bytes";

	@Test
	void generatesValidTokenAndExtractsUserId() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(
				new AppProperties("http://localhost:8080", new AppProperties.JwtProperties(TEST_SECRET, 60_000L))
		);

		String token = adapter.generateToken("user-123");

		assertTrue(adapter.isTokenValid(token));
		assertEquals("user-123", adapter.extractUserId(token));
	}

	@Test
	void rejectsExpiredToken() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(
				new AppProperties("http://localhost:8080", new AppProperties.JwtProperties(TEST_SECRET, -5_000L))
		);

		String expiredToken = adapter.generateToken("user-123");

		assertFalse(adapter.isTokenValid(expiredToken));
	}

	@Test
	void rejectsMalformedToken() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(
				new AppProperties("http://localhost:8080", new AppProperties.JwtProperties(TEST_SECRET, 60_000L))
		);

		assertFalse(adapter.isTokenValid("not-a-valid-jwt"));
	}
}
