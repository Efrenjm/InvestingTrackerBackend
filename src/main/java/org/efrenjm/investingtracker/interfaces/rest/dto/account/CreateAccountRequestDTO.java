package org.efrenjm.investingtracker.interfaces.rest.dto.account;

import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.efrenjm.investingtracker.application.dto.CreateAccountCommand;
import org.efrenjm.investingtracker.domain.model.organization.AccountConfig;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateAccountRequestDTO {
	@NotBlank(message = "organizationId is required")
	private String organizationId;

	@NotBlank(message = "name is required")
	private String name;

	private String description;

	@NotBlank(message = "type is required")
	private String type;

	private Double available;
	private List<String> tags;
	private AccountConfig config;

	/* Debit */
	private Double goal;

	/* Assets */
	private String asset;
	private Double currentPrice;
	private Double averageCost;

	/* Credit */
	private Double currentDebt;
	private Double creditLimit;

	@AssertFalse(message = "Asset accounts must have an asset name and an average cost")
	public boolean isAssetPropertiesMissing() {
		if (type != null && type.equalsIgnoreCase(AccountType.ASSET.getValue())) {
			return asset == null || averageCost == null;
		}
		return false;
	}

	@AssertFalse(message = "Credit accounts must have a current debt")
	public boolean isCreditPropertiesMissing() {
		if (type != null && type.equalsIgnoreCase(AccountType.CREDIT.getValue())) {
			return currentDebt == null;
		}
		return false;
	}

	public CreateAccountCommand toCommand() {
		return new CreateAccountCommand(
				organizationId,
				name,
				description,
				AccountType.fromValue(type),
				available,
				tags,
				config,
				goal,
				asset,
				currentPrice,
				averageCost,
				currentDebt,
				creditLimit
		);
	}
}
