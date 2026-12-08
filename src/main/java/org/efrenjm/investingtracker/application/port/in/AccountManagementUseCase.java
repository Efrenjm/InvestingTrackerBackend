package org.efrenjm.investingtracker.application.port.in;

import org.efrenjm.investingtracker.application.dto.AccountSummary;
import org.efrenjm.investingtracker.application.dto.CreateAccountCommand;
import org.efrenjm.investingtracker.domain.model.organization.Account;
import reactor.core.publisher.Mono;

import java.util.List;

public interface AccountManagementUseCase {
	Mono<List<AccountSummary>> getAllUserAccounts(String userId);

	Mono<List<AccountSummary>> getOrganizationAccounts(String userId, String organizationId);

	Mono<Account> getAccount(String userId, String organizationId, String accountId);

	Mono<Account> createAccount(String userId, CreateAccountCommand command);

	Mono<Void> deleteAccount(String userId, String organizationId, String accountId);
}
