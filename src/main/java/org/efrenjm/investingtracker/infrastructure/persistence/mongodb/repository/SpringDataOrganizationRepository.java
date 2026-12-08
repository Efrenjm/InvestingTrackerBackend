package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.OrganizationDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface SpringDataOrganizationRepository extends ReactiveMongoRepository<OrganizationDocument, ObjectId> {
}
