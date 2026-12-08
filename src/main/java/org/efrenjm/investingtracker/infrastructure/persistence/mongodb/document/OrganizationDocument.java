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
@Document(collection = "organizations")
public class OrganizationDocument {
	@Id
	@Field("_id")
	private ObjectId id;

	private String name;
	private String description;
	private List<UserRoleSubDocument> members;

	@Field("created_by")
	private ObjectId createdBy;

	@Field("created_at")
	private Instant createdAt;

	@Field("updated_at")
	private Instant updatedAt;

	private List<AccountSubDocument> accounts;
	private OrganizationConfigSubDocument configuration;

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class UserRoleSubDocument {
		private ObjectId user;
		private String roleName;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class AccountSubDocument {
		@Field("_id")
		private ObjectId id;
		private String name;
		private String description;
		private String type;
		private Double available;
		private List<String> tags;
		@Field("created_at")
		private Instant createdAt;
		@Field("updated_at")
		private Instant updatedAt;
		@Field("account_config")
		private AccountConfigSubDocument accountConfig;
		private List<RuleSubDocument> rules;
		private Double goal;
		private String asset;
		@Field("current_price")
		private Double currentPrice;
		@Field("average_cost")
		private Double averageCost;
		@Field("current_debt")
		private Double currentDebt;
		@Field("credit_limit")
		private Double creditLimit;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class AccountConfigSubDocument {
		private String color;
		private String icon;
		private Boolean visible;
		private String image;
		@Field("included_in_net_sum")
		private Boolean includedInNetSum;
		private String group;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class OrganizationConfigSubDocument {
		private List<RoleSubDocument> roles;
		private List<RuleSubDocument> rules;
		private List<TransactionCategorySubDocument> transactionCategories;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class RoleSubDocument {
		private String name;
		private String description;
		private PermissionsSubDocument permissions;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class PermissionsSubDocument {
		private Boolean createAccounts;
		private Boolean createTransactions;
		private Boolean createRules;
		private Boolean addMembers;
		private Boolean editOrganization;
		private Boolean editAccounts;
		private Boolean editTransactions;
		private Boolean editRules;
		private Boolean editUserRoles;
		private Boolean viewAccounts;
		private Boolean viewTransactions;
		private Boolean viewRules;
		private Boolean viewUserRoles;
		private Boolean deleteOrganization;
		private Boolean deleteAccounts;
		private Boolean deleteTransactions;
		private Boolean deleteRules;
		private Boolean removeUsers;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class RuleSubDocument {
		@Field("_id")
		private String id;
		private String name;
		private String description;
		private RuleConfigSubDocument ruleConfig;
		@Field("created_at")
		private Instant createdAt;
		@Field("updated_at")
		private Instant updatedAt;
		private List<String> tags;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class RuleConfigSubDocument {
		private String type;
		private Boolean automatic;
		@Field("from_accounts")
		private List<TransactionDocument.AccountAllocationSubDocument> fromAccounts;
		@Field("to_accounts")
		private List<TransactionDocument.AccountAllocationSubDocument> toAccounts;
		@Field("total_amount")
		private Double totalAmount;
		@Field("transaction_categories")
		private List<String> transactionCategories;
		@Field("initial_date")
		private Instant initialDate;
		private PeriodicitySubDocument periodicity;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class PeriodicitySubDocument {
		private int amount;
		private String period;
	}

	@NoArgsConstructor
	@AllArgsConstructor
	@Builder
	@Getter
	@Setter
	public static class TransactionCategorySubDocument {
		private String name;
		private String color;
		private String icon;
		private String type;
	}
}
