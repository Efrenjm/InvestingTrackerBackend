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
import java.util.Optional;

@Component
public class JwtTokenAdapter implements TokenProviderPort {
	private static final String ISSUER = "investing-tracker";
	private static final String TOKEN_VERSION_CLAIM = "tv";

	private final SecretKey key;
	private final long expirationMs;

	public JwtTokenAdapter(AppProperties appProperties) {
		this.key = Keys.hmacShaKeyFor(appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
		this.expirationMs = appProperties.jwt().expirationMs();
	}

	@Override
	public String generateToken(String userId, long tokenVersion) {
		Instant now = Instant.now();
		Instant expiry = now.plusMillis(expirationMs);
		return Jwts.builder()
				.issuer(ISSUER)
				.subject(userId)
				.claim(TOKEN_VERSION_CLAIM, tokenVersion)
				.claim(Claims.ISSUED_AT, now.getEpochSecond())
				.claim(Claims.EXPIRATION, expiry.getEpochSecond())
				.signWith(key)
				.compact();
	}

	@Override
	public Optional<TokenClaims> parseValidToken(String token) {
		if (token == null || token.isBlank()) {
			return Optional.empty();
		}
		try {
			Claims payload = Jwts.parser()
					.verifyWith(key)
					.requireIssuer(ISSUER)
					.build()
					.parseSignedClaims(token)
					.getPayload();
			String subject = payload.getSubject();
			Object versionObj = payload.get(TOKEN_VERSION_CLAIM);
			if (payload.get(Claims.EXPIRATION) == null
					|| subject == null || subject.isBlank()
					|| !(versionObj instanceof Number versionNumber)) {
				return Optional.empty();
			}
			return Optional.of(new TokenClaims(subject, versionNumber.longValue()));
		} catch (JwtException | IllegalArgumentException _) {
			return Optional.empty();
		}
	}
}
