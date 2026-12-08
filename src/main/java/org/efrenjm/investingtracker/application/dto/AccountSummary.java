package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.organization.Account;
import org.efrenjm.investingtracker.domain.model.organization.AccountConfig;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;

import java.util.List;

public record AccountSummary(
		String id,
		String name,
		String description,
		AccountType type,
		Double available,
		List<String> tags,
		AccountConfig accountConfig
) {
	public static AccountSummary from(Account account) {
		return new AccountSummary(
				account.getId(),
				account.getName(),
				account.getDescription(),
				account.getType(),
				account.getAvailable(),
				account.getTags(),
				account.getAccountConfig()
		);
	}
}
