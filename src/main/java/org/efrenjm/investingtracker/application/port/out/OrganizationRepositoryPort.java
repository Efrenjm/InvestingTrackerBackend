package org.efrenjm.investingtracker.application.port.out;

import org.efrenjm.investingtracker.domain.model.organization.Organization;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

public interface OrganizationRepositoryPort {
	Mono<Organization> findById(String id);

	Flux<Organization> findAllByIds(Collection<String> ids);

	Mono<Organization> save(Organization organization);

	Mono<Void> deleteById(String id);
}
