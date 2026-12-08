package org.efrenjm.investingtracker.application.port.out;

import java.util.Optional;

public interface TokenProviderPort {
	record TokenClaims(String userId, long tokenVersion) {
	}

	String generateToken(String userId, long tokenVersion);

	Optional<TokenClaims> parseValidToken(String token);
}
