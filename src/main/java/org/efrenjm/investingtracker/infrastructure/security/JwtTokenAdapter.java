package org.efrenjm.investingtracker.infrastructure.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class JwtTokenAdapter implements TokenProviderPort {
	private final SecretKey key;
	private final long expirationMs;

	public JwtTokenAdapter(AppProperties appProperties) {
		this.key = Keys.hmacShaKeyFor(appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
		this.expirationMs = appProperties.jwt().expirationMs();
	}

	@Override
	public String generateToken(String userId) {
		Instant now = Instant.now();
		Instant expiry = now.plusMillis(expirationMs);
		return Jwts.builder()
				.issuer("investing-tracker")
				.subject(userId)
				.claim(Claims.ISSUED_AT, now.getEpochSecond())
				.claim(Claims.EXPIRATION, expiry.getEpochSecond())
				.signWith(key)
				.compact();
	}

	@Override
	public boolean isTokenValid(String token) {
		try {
			Claims payload = Jwts.parser()
					.verifyWith(key)
					.build()
					.parseSignedClaims(token)
					.getPayload();
			return payload.get(Claims.EXPIRATION) != null;
		} catch (JwtException | IllegalArgumentException _) {
			return false;
		}
	}

	@Override
	public String extractUserId(String token) {
		return Jwts.parser()
				.verifyWith(key)
				.build()
				.parseSignedClaims(token)
				.getPayload()
				.getSubject();
	}
}
