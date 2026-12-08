package org.efrenjm.investingtracker.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		String baseUrl,
		JwtProperties jwt
) {
	public record JwtProperties(
			String secret,
			long expirationMs
	) {
	}
}
