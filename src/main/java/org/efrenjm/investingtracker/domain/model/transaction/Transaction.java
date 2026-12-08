package org.efrenjm.investingtracker.domain.model.transaction;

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
public class Transaction {
	private String id;
	private String name;
	private String description;
	private String type;
	@Builder.Default
	private List<AccountAllocation> fromAccounts = new ArrayList<>();
	@Builder.Default
	private List<AccountAllocation> toAccounts = new ArrayList<>();
	private Double totalAmount;
	@Builder.Default
	private List<String> categories = new ArrayList<>();
	private Instant transactionDate;
	private Instant createdAt;
	private Instant updatedAt;
}
