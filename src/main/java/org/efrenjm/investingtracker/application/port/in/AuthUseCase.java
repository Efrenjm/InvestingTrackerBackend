package org.efrenjm.investingtracker.application.port.in;

import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Mono;

public interface AuthUseCase {
	Mono<String> login(String email, String password);

	Mono<User> register(String email, String password);

	Mono<User> verifyCode(String userId, String code);

	Mono<Void> refreshVerificationCode(String userId);

	Mono<Void> requestEmailUpdate(String userId, String newEmail);

	Mono<Void> updatePassword(String userId, String oldPassword, String newPassword);
}
