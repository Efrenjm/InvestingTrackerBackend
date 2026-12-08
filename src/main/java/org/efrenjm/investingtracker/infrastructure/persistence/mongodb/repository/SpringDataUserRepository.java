package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.UserDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface SpringDataUserRepository extends ReactiveMongoRepository<UserDocument, ObjectId> {
	Mono<UserDocument> findByEmail(String email);

	Mono<Boolean> existsByEmail(String email);

	Flux<UserDocument> findAllByUpdateEmailRequest(String updateEmailRequest);
}
