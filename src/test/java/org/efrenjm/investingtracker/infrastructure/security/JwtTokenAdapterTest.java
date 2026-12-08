package org.efrenjm.investingtracker.infrastructure.security;

import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenAdapterTest {
	private static final String TEST_SECRET = "test-secret-key-for-investing-tracker-at-least-32-bytes";

	private AppProperties properties(long expirationMs) {
		return new AppProperties(
				"http://localhost:8080",
				new AppProperties.JwtProperties(TEST_SECRET, expirationMs),
				new AppProperties.CookieProperties(false, "Lax")
		);
	}

	@Test
	void generatesValidTokenAndExtractsUserIdAndTokenVersion() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(properties(60_000L));

		String token = adapter.generateToken("user-123", 4L);
		Optional<TokenProviderPort.TokenClaims> parsed = adapter.parseValidToken(token);

		assertTrue(parsed.isPresent());
		assertEquals("user-123", parsed.get().userId());
		assertEquals(4L, parsed.get().tokenVersion());
	}

	@Test
	void rejectsExpiredToken() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(properties(-5_000L));

		String expiredToken = adapter.generateToken("user-123", 0L);

		assertTrue(adapter.parseValidToken(expiredToken).isEmpty());
	}

	@Test
	void rejectsMalformedToken() {
		JwtTokenAdapter adapter = new JwtTokenAdapter(properties(60_000L));

		assertTrue(adapter.parseValidToken("not-a-valid-jwt").isEmpty());
		assertTrue(adapter.parseValidToken(null).isEmpty());
	}
}
