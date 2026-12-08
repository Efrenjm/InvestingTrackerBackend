package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.exception.ResourceConflictException;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper.UserDocumentMapper;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository.SpringDataUserRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MongoUserRepositoryAdapter implements UserRepositoryPort {
	private final SpringDataUserRepository repository;

	@Override
	public Mono<User> findById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.findById(new ObjectId(id)).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Flux<User> findAllByIds(Collection<String> ids) {
		if (ids == null || ids.isEmpty()) {
			return Flux.empty();
		}
		List<ObjectId> objectIds = ids.stream()
				.filter(id -> id != null && ObjectId.isValid(id))
				.map(ObjectId::new)
				.toList();
		if (objectIds.isEmpty()) {
			return Flux.empty();
		}
		return repository.findAllById(objectIds).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<User> findByEmail(String email) {
		if (email == null) {
			return Mono.empty();
		}
		return repository.findByEmail(email).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<Boolean> existsByEmail(String email) {
		if (email == null) {
			return Mono.just(false);
		}
		return repository.existsByEmail(email);
	}

	@Override
	public Flux<User> findAllByPendingEmail(String email) {
		if (email == null) {
			return Flux.empty();
		}
		return repository.findAllByUpdateEmailRequest(email)
				.map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<User> save(User user) {
		return repository.save(UserDocumentMapper.toDocument(user))
				.map(UserDocumentMapper::toDomain)
				.onErrorMap(DuplicateKeyException.class,
						_ -> new ResourceConflictException("Email is already in use"));
	}

	@Override
	public Mono<Void> deleteById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.deleteById(new ObjectId(id));
	}
}
