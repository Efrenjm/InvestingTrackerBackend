package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.TransactionDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface SpringDataTransactionRepository extends ReactiveMongoRepository<TransactionDocument, ObjectId> {
}
