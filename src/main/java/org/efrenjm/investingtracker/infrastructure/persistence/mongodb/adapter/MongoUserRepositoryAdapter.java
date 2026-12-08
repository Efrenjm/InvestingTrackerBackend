package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper.UserDocumentMapper;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository.SpringDataUserRepository;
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
	public Mono<User> findByEmailAndPhoneNumber(String email, String phone) {
		return repository.findByEmailAndPhoneNumber(email, phone).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<User> findByEmail(String email) {
		return repository.findByEmail(email).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<User> findByPhoneNumber(String phone) {
		return repository.findByPhoneNumber(phone).map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<Boolean> existsByEmailOrPhoneNumber(String email, String phone) {
		if (email != null && phone != null) {
			return repository.existsByEmailOrPhoneNumber(email, phone);
		}
		if (email != null) {
			return repository.existsByEmail(email);
		}
		if (phone != null) {
			return repository.existsByPhoneNumber(phone);
		}
		return Mono.just(false);
	}

	@Override
	public Flux<User> findAllByPendingEmailOrPhone(String email, String phone) {
		if (email != null && phone != null) {
			return repository.findAllByUpdateEmailRequestOrUpdatePhoneRequest(email, phone)
					.map(UserDocumentMapper::toDomain);
		}
		if (email != null) {
			return repository.findAllByUpdateEmailRequest(email)
					.map(UserDocumentMapper::toDomain);
		}
		if (phone != null) {
			return repository.findAllByUpdatePhoneRequest(phone)
					.map(UserDocumentMapper::toDomain);
		}
		return Flux.empty();
	}

	@Override
	public Mono<User> save(User user) {
		return repository.save(UserDocumentMapper.toDocument(user))
				.map(UserDocumentMapper::toDomain);
	}

	@Override
	public Mono<Void> deleteById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.deleteById(new ObjectId(id));
	}
}
