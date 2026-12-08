package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.application.port.out.TransactionRepositoryPort;
import org.efrenjm.investingtracker.domain.model.transaction.Transaction;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper.TransactionDocumentMapper;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository.SpringDataTransactionRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class MongoTransactionRepositoryAdapter implements TransactionRepositoryPort {
	private final SpringDataTransactionRepository repository;

	@Override
	public Mono<Transaction> findById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.findById(new ObjectId(id)).map(TransactionDocumentMapper::toDomain);
	}

	@Override
	public Mono<Transaction> save(Transaction transaction) {
		return repository.save(TransactionDocumentMapper.toDocument(transaction))
				.map(TransactionDocumentMapper::toDomain);
	}

	@Override
	public Mono<Void> deleteById(String id) {
		if (id == null || !ObjectId.isValid(id)) {
			return Mono.empty();
		}
		return repository.deleteById(new ObjectId(id));
	}
}
