package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.organization.AccountConfig;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;

import java.util.List;

public record CreateAccountCommand(
		String organizationId,
		String name,
		String description,
		AccountType type,
		Double available,
		List<String> tags,
		AccountConfig config,
		Double goal,
		String asset,
		Double currentPrice,
		Double averageCost,
		Double currentDebt,
		Double creditLimit
) {
}
