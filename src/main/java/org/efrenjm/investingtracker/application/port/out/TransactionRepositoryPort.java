package org.efrenjm.investingtracker.application.port.out;

import org.efrenjm.investingtracker.domain.model.transaction.Transaction;
import reactor.core.publisher.Mono;

public interface TransactionRepositoryPort {
	Mono<Transaction> findById(String id);

	Mono<Transaction> save(Transaction transaction);

	Mono<Void> deleteById(String id);
}
