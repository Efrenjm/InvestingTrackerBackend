package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.out.TransactionalPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class MongoTransactionalAdapter implements TransactionalPort {
	private final TransactionalOperator transactionalOperator;

	@Override
	public <T> Mono<T> executeInTransaction(Mono<T> operation) {
		return operation.as(transactionalOperator::transactional);
	}
}
