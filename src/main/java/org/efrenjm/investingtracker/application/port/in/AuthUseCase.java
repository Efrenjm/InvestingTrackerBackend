package org.efrenjm.investingtracker.application.port.in;

import reactor.core.publisher.Mono;

public interface AuthUseCase {
	Mono<String> login(String email, String password);

	Mono<Void> logout(String userId);

	Mono<Void> register(String email, String password);

	Mono<Void> verifyRegistrationCode(String email, String code);

	Mono<Void> refreshVerificationCode(String email);

	Mono<Void> requestEmailUpdate(String userId, String newEmail);

	Mono<Void> verifyEmailUpdateCode(String userId, String code);

	Mono<Void> updatePassword(String userId, String oldPassword, String newPassword);
}
