package org.efrenjm.investingtracker.application.port.in;

import org.efrenjm.investingtracker.domain.model.user.CodeUsage;
import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Mono;

public interface AuthUseCase {
	Mono<String> login(String email, String phone, String password);

	Mono<User> register(String email, String phone, String password);

	Mono<User> verifyCode(String userId, String code);

	Mono<Void> refreshVerificationCode(String userId, CodeUsage codeUsage);

	Mono<Void> requestEmailUpdate(String userId, String newEmail);

	Mono<Void> requestPhoneUpdate(String userId, String newPhone);

	Mono<Void> updatePassword(String userId, String oldPassword, String newPassword);
}
