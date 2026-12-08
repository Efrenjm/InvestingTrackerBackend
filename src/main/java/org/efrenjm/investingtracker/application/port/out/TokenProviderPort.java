package org.efrenjm.investingtracker.application.port.out;

public interface TokenProviderPort {
	String generateToken(String userId);

	boolean isTokenValid(String token);

	String extractUserId(String token);
}
