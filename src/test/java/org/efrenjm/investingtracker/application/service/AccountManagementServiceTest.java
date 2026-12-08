package org.efrenjm.investingtracker.application.service;

import org.efrenjm.investingtracker.application.dto.CreateAccountCommand;
import org.efrenjm.investingtracker.application.port.out.OrganizationRepositoryPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.exception.AuthorizationDomainException;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.organization.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountManagementServiceTest {

	@Mock
	private UserRepositoryPort userRepositoryPort;
	@Mock
	private OrganizationRepositoryPort organizationRepositoryPort;

	private AccountManagementService accountManagementService;

	@BeforeEach
	void setUp() {
		accountManagementService = new AccountManagementService(userRepositoryPort, organizationRepositoryPort);
	}

	@Test
	void getOrganizationAccountsRejectsNonMember() {
		Organization org = Organization.builder()
				.id("org-1")
				.members(new ArrayList<>(List.of(new UserRole("other-user", "OWNER"))))
				.build();

		when(organizationRepositoryPort.findById("org-1")).thenReturn(Mono.just(org));

		StepVerifier.create(accountManagementService.getOrganizationAccounts("u1", "org-1"))
				.expectError(AuthorizationDomainException.class)
				.verify();
	}

	@Test
	void createAccountAddsAccountToOrganization() {
		Organization org = Organization.builder()
				.id("org-1")
				.members(new ArrayList<>(List.of(new UserRole("u1", "OWNER"))))
				.accounts(new ArrayList<>())
				.build();

		when(organizationRepositoryPort.findById("org-1")).thenReturn(Mono.just(org));
		when(organizationRepositoryPort.save(any(Organization.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		CreateAccountCommand cmd = new CreateAccountCommand(
				"org-1", "Savings", "Emergency fund", AccountType.DEBIT, 500.0,
				List.of("cash"), null, 1000.0, null, null, null, null, null
		);

		StepVerifier.create(accountManagementService.createAccount("u1", cmd))
				.expectNextMatches(acc -> "Savings".equals(acc.getName()) && acc.getType() == AccountType.DEBIT)
				.verifyComplete();
	}
}
