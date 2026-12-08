package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;
import org.efrenjm.investingtracker.domain.model.transaction.AccountAllocation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString
public class RuleConfig {
	private String type;
	private Boolean automatic;
	@Builder.Default
	private List<AccountAllocation> fromAccounts = new ArrayList<>();
	@Builder.Default
	private List<AccountAllocation> toAccounts = new ArrayList<>();
	private Double totalAmount;
	@Builder.Default
	private List<String> transactionCategories = new ArrayList<>();
	private Instant initialDate;
	private Periodicity periodicity;
}
