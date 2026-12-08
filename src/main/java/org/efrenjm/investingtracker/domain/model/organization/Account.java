package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString
public class Account {
	private String id;
	private String name;
	private String description;
	private AccountType type;
	private Double available;
	@Builder.Default
	private List<String> tags = new ArrayList<>();
	private Instant createdAt;
	private Instant updatedAt;
	private AccountConfig accountConfig;
	@Builder.Default
	private List<Rule> rules = new ArrayList<>();

	/* Debit */
	private Double goal;

	/* Assets */
	private String asset;
	private Double currentPrice;
	private Double averageCost;

	/* Credit */
	private Double currentDebt;
	private Double creditLimit;
}
