package org.efrenjm.investingtracker.application.service;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.dto.AccountSummary;
import org.efrenjm.investingtracker.application.dto.CreateAccountCommand;
import org.efrenjm.investingtracker.application.port.in.AccountManagementUseCase;
import org.efrenjm.investingtracker.application.port.out.OrganizationRepositoryPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.exception.AuthorizationDomainException;
import org.efrenjm.investingtracker.domain.exception.ResourceNotFoundException;
import org.efrenjm.investingtracker.domain.model.organization.Account;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class AccountManagementService implements AccountManagementUseCase {
	private static final String NOT_FOUND_SUFFIX = " not found";

	private final UserRepositoryPort userRepositoryPort;
	private final OrganizationRepositoryPort organizationRepositoryPort;

	@Override
	public Mono<List<AccountSummary>> getAllUserAccounts(String userId) {
		return userRepositoryPort.findById(userId)
				.switchIfEmpty(Mono.error(new ResourceNotFoundException("User with id " + userId + NOT_FOUND_SUFFIX)))
				.flatMap(user -> {
					List<String> orgIds = user.getOrganizationIds();
					if (orgIds == null || orgIds.isEmpty()) {
						return Mono.just(List.of());
					}
					return organizationRepositoryPort.findAllByIds(orgIds)
							.flatMapIterable(org -> org.getAccounts() == null ? List.of() : org.getAccounts())
							.map(AccountSummary::from)
							.collectList();
				});
	}

	@Override
	public Mono<List<AccountSummary>> getOrganizationAccounts(String userId, String organizationId) {
		return findAuthorizedOrganization(userId, organizationId)
				.map(org -> org.getAccounts() == null
						? List.<AccountSummary>of()
						: org.getAccounts().stream().map(AccountSummary::from).toList());
	}

	@Override
	public Mono<Account> getAccount(String userId, String organizationId, String accountId) {
		return findAuthorizedOrganization(userId, organizationId)
				.flatMap(org -> org.findAccountById(accountId)
						.map(Mono::just)
						.orElseGet(() -> Mono.error(new ResourceNotFoundException("Account with id " + accountId + NOT_FOUND_SUFFIX))));
	}

	@Override
	public Mono<Account> createAccount(String userId, CreateAccountCommand command) {
		return findAuthorizedOrganization(userId, command.organizationId())
				.flatMap(org -> {
					Instant now = Instant.now();
					Account account = Account.builder()
							.name(command.name())
							.description(command.description())
							.type(command.type())
							.available(command.available() != null ? command.available() : 0.0)
							.tags(command.tags() != null ? new ArrayList<>(command.tags()) : new ArrayList<>())
							.accountConfig(command.config())
							.goal(command.goal())
							.asset(command.asset())
							.currentPrice(command.currentPrice())
							.averageCost(command.averageCost())
							.currentDebt(command.currentDebt())
							.creditLimit(command.creditLimit())
							.createdAt(now)
							.updatedAt(now)
							.build();

					org.addAccount(account);
					org.setUpdatedAt(now);

					return organizationRepositoryPort.save(org)
							.map(savedOrg -> savedOrg.getAccounts().getLast());
				});
	}

	@Override
	public Mono<Void> deleteAccount(String userId, String organizationId, String accountId) {
		return findAuthorizedOrganization(userId, organizationId)
				.flatMap(org -> {
					if (!org.removeAccount(accountId)) {
						return Mono.error(new ResourceNotFoundException("Account with id " + accountId + NOT_FOUND_SUFFIX));
					}
					org.setUpdatedAt(Instant.now());
					return organizationRepositoryPort.save(org).then();
				});
	}

	private Mono<Organization> findAuthorizedOrganization(String userId, String organizationId) {
		return organizationRepositoryPort.findById(organizationId)
				.switchIfEmpty(Mono.error(new ResourceNotFoundException("Organization with id " + organizationId + NOT_FOUND_SUFFIX)))
				.flatMap(org -> {
					if (!org.hasMember(userId)) {
						return Mono.error(new AuthorizationDomainException("User is not a member of this organization"));
					}
					return Mono.just(org);
				});
	}
}
