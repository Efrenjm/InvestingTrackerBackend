package org.efrenjm.investingtracker.application.port.out;

import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

public interface UserRepositoryPort {
	Mono<User> findById(String id);

	Flux<User> findAllByIds(Collection<String> ids);

	Mono<User> findByEmailAndPhoneNumber(String email, String phone);

	Mono<User> findByEmail(String email);

	Mono<User> findByPhoneNumber(String phone);

	Mono<Boolean> existsByEmailOrPhoneNumber(String email, String phone);

	Flux<User> findAllByPendingEmailOrPhone(String email, String phone);

	Mono<User> save(User user);

	Mono<Void> deleteById(String id);
}
