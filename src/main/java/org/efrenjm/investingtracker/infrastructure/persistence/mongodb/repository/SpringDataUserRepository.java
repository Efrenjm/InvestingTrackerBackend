package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.UserDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface SpringDataUserRepository extends ReactiveMongoRepository<UserDocument, ObjectId> {
	Mono<UserDocument> findByEmailAndPhoneNumber(String email, String phoneNumber);

	Mono<UserDocument> findByEmail(String email);

	Mono<UserDocument> findByPhoneNumber(String phoneNumber);

	Mono<Boolean> existsByEmailOrPhoneNumber(String email, String phoneNumber);

	Mono<Boolean> existsByEmail(String email);

	Mono<Boolean> existsByPhoneNumber(String phoneNumber);

	Flux<UserDocument> findAllByUpdateEmailRequestOrUpdatePhoneRequest(String updateEmailRequest, String updatePhoneRequest);

	Flux<UserDocument> findAllByUpdateEmailRequest(String updateEmailRequest);

	Flux<UserDocument> findAllByUpdatePhoneRequest(String updatePhoneRequest);
}
