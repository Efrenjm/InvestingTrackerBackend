package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.adapter;

import org.efrenjm.investingtracker.domain.exception.ResourceConflictException;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.UserDocument;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.repository.SpringDataUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoUserRepositoryAdapterTest {

	@Mock
	private SpringDataUserRepository repository;

	private MongoUserRepositoryAdapter adapter;

	@BeforeEach
	void setUp() {
		adapter = new MongoUserRepositoryAdapter(repository);
	}

	@Test
	void saveMapsDuplicateKeyExceptionToResourceConflictException() {
		User user = User.builder()
				.email("dup@example.com")
				.active(true)
				.build();

		when(repository.save(any(UserDocument.class)))
				.thenReturn(Mono.error(new DuplicateKeyException("E11000 duplicate key error")));

		StepVerifier.create(adapter.save(user))
				.expectErrorMatches(ex -> ex instanceof ResourceConflictException
						&& "Email is already in use".equals(ex.getMessage()))
				.verify();
	}
}
