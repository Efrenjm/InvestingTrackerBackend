package org.efrenjm.investingtracker.application.port.out;

import reactor.core.publisher.Mono;

public interface TransactionalPort {
	<T> Mono<T> executeInTransaction(Mono<T> operation);
}
