package org.efrenjm.investingtracker.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		String baseUrl,
		JwtProperties jwt,
		CookieProperties cookie
) {
	public record JwtProperties(
			String secret,
			long expirationMs
	) {
	}

	public record CookieProperties(
			boolean secure,
			String sameSite
	) {
	}
}
