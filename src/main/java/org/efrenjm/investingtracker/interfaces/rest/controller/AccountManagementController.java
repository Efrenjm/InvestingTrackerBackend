package org.efrenjm.investingtracker.interfaces.rest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.dto.AccountSummary;
import org.efrenjm.investingtracker.application.port.in.AccountManagementUseCase;
import org.efrenjm.investingtracker.domain.model.organization.Account;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedPrincipal;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedUser;
import org.efrenjm.investingtracker.interfaces.rest.dto.account.CreateAccountRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/account")
public class AccountManagementController {
	private final AccountManagementUseCase accountManagementUseCase;

	@GetMapping
	public Mono<ResponseEntity<List<AccountSummary>>> getAllAccounts(
			@RequestParam(required = false) String organizationId,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		if (organizationId == null || organizationId.isBlank()) {
			return accountManagementUseCase.getAllUserAccounts(principal.userId())
					.map(ResponseEntity::ok);
		}
		return accountManagementUseCase.getOrganizationAccounts(principal.userId(), organizationId)
				.map(ResponseEntity::ok);
	}

	@GetMapping("/{accountId}")
	public Mono<ResponseEntity<Account>> getAccount(
			@PathVariable String accountId,
			@RequestParam String organizationId,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return accountManagementUseCase.getAccount(principal.userId(), organizationId, accountId)
				.map(ResponseEntity::ok);
	}

	@PostMapping
	public Mono<ResponseEntity<AccountSummary>> createAccount(
			@Valid @RequestBody CreateAccountRequestDTO request,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return accountManagementUseCase.createAccount(principal.userId(), request.toCommand())
				.map(account -> ResponseEntity.created(URI.create("/account/" + account.getId()))
						.body(AccountSummary.from(account)));
	}

	@DeleteMapping("/{accountId}")
	public Mono<ResponseEntity<Void>> deleteAccount(
			@PathVariable String accountId,
			@RequestParam String organizationId,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return accountManagementUseCase.deleteAccount(principal.userId(), organizationId, accountId)
				.thenReturn(ResponseEntity.noContent().build());
	}
}
