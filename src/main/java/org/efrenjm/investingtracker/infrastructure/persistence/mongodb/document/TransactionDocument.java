package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@Document(collection = "transactions")
public class TransactionDocument {
	@Id
	@Field("_id")
	private ObjectId id;

	private String name;
	private String description;
	private String type;

	@Field("from_accounts")
	private List<AccountAllocationSubDocument> fromAccounts;

	@Field("to_accounts")
	private List<AccountAllocationSubDocument> toAccounts;

	@Field("total_amount")
	private Double totalAmount;

	private List<String> categories;

	@Field("transaction_date")
	private Instant transactionDate;

	@Field("created_at")
	private Instant createdAt;

	@Field("updated_at")
	private Instant updatedAt;

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class AccountAllocationSubDocument {
		private ObjectId account;
		private double amount;
	}
}
