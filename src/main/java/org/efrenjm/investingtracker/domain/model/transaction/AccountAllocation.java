package org.efrenjm.investingtracker.domain.model.transaction;

import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@ToString
public class AccountAllocation {
	private String accountId;
	private double amount;
}
