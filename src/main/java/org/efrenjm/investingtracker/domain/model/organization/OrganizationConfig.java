package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@ToString
public class OrganizationConfig {
	@Builder.Default
	private List<Role> roles = new ArrayList<>();
	@Builder.Default
	private List<Rule> rules = new ArrayList<>();
	@Builder.Default
	private List<TransactionCategory> transactionCategories = new ArrayList<>();
}
