package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.application.port.out.OrganizationRepositoryPort;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper.OrganizationDocumentMapper;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository.SpringDataOrganizationRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MongoOrganizationRepositoryAdapter implements OrganizationRepositoryPort {
	private final SpringDataOrganizationRepository repository;

	@Override
	public Mono<Organization> findById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.findById(new ObjectId(id)).map(OrganizationDocumentMapper::toDomain);
	}

	@Override
	public Flux<Organization> findAllByIds(Collection<String> ids) {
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
		return repository.findAllById(objectIds).map(OrganizationDocumentMapper::toDomain);
	}

	@Override
	public Mono<Organization> save(Organization organization) {
		return repository.save(OrganizationDocumentMapper.toDocument(organization))
				.map(OrganizationDocumentMapper::toDomain);
	}

	@Override
	public Mono<Void> deleteById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.deleteById(new ObjectId(id));
	}
}
