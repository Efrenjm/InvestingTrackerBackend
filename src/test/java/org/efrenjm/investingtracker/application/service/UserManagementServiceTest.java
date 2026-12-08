package org.efrenjm.investingtracker.application.service;

import org.efrenjm.investingtracker.application.dto.UpdateProfileCommand;
import org.efrenjm.investingtracker.application.port.out.OrganizationRepositoryPort;
import org.efrenjm.investingtracker.application.port.out.TransactionalPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementServiceTest {

	@Mock
	private UserRepositoryPort userRepositoryPort;
	@Mock
	private OrganizationRepositoryPort organizationRepositoryPort;
	@Mock
	private TransactionalPort transactionalPort;

	private UserManagementService userManagementService;

	@BeforeEach
	void setUp() {
		userManagementService = new UserManagementService(
				userRepositoryPort,
				organizationRepositoryPort,
				transactionalPort
		);
	}

	@Test
	void updateProfileUpdatesUserFields() {
		User user = User.builder().id("u1").email("a@b.com").build();
		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		UpdateProfileCommand cmd = new UpdateProfileCommand("alice", "Alice", null, "Smith", "pic.png");

		StepVerifier.create(userManagementService.updateProfile("u1", cmd))
				.expectNextMatches(res -> "alice".equals(res.username()) && "Alice".equals(res.firstName()))
				.verifyComplete();
	}

	@Test
	void joinOrganizationUpdatesBothUserAndOrganization() {
		User user = User.builder().id("u1").organizationIds(new ArrayList<>()).build();
		Organization org = Organization.builder().id("org-1").name("Team").members(new ArrayList<>()).build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(organizationRepositoryPort.findById("org-1")).thenReturn(Mono.just(org));
		when(organizationRepositoryPort.save(any(Organization.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
		when(transactionalPort.executeInTransaction(any())).thenAnswer(inv -> inv.getArgument(0));

		StepVerifier.create(userManagementService.joinOrganization("u1", "org-1"))
				.expectNextMatches(res -> "u1".equals(res.id()))
				.verifyComplete();

		assertTrue(user.getOrganizationIds().contains("org-1"));
		assertTrue(org.hasMember("u1"));
	}
}
