package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.domain.model.organization.*;
import org.efrenjm.investingtracker.domain.model.transaction.AccountAllocation;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.OrganizationDocument;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.TransactionDocument;

import java.util.ArrayList;
import java.util.List;

public final class OrganizationDocumentMapper {
	private OrganizationDocumentMapper() {
	}

	public static Organization toDomain(OrganizationDocument doc) {
		if (doc == null) {
			return null;
		}
		return Organization.builder()
				.id(doc.getId() != null ? doc.getId().toHexString() : null)
				.name(doc.getName())
				.description(doc.getDescription())
				.members(doc.getMembers() != null
						? new ArrayList<>(doc.getMembers().stream().map(OrganizationDocumentMapper::toDomainUserRole).toList())
						: new ArrayList<>())
				.createdBy(doc.getCreatedBy() != null ? doc.getCreatedBy().toHexString() : null)
				.createdAt(doc.getCreatedAt())
				.updatedAt(doc.getUpdatedAt())
				.accounts(doc.getAccounts() != null
						? new ArrayList<>(doc.getAccounts().stream().map(OrganizationDocumentMapper::toDomainAccount).toList())
						: new ArrayList<>())
				.configuration(toDomainConfig(doc.getConfiguration()))
				.build();
	}

	public static OrganizationDocument toDocument(Organization domain) {
		if (domain == null) {
			return null;
		}
		return OrganizationDocument.builder()
				.id(toObjectIdOrNull(domain.getId()))
				.name(domain.getName())
				.description(domain.getDescription())
				.members(domain.getMembers() != null
						? new ArrayList<>(domain.getMembers().stream().map(OrganizationDocumentMapper::toDocUserRole).toList())
						: new ArrayList<>())
				.createdBy(toObjectIdOrNull(domain.getCreatedBy()))
				.createdAt(domain.getCreatedAt())
				.updatedAt(domain.getUpdatedAt())
				.accounts(domain.getAccounts() != null
						? new ArrayList<>(domain.getAccounts().stream().map(OrganizationDocumentMapper::toDocAccount).toList())
						: new ArrayList<>())
				.configuration(toDocConfig(domain.getConfiguration()))
				.build();
	}

	private static UserRole toDomainUserRole(OrganizationDocument.UserRoleSubDocument doc) {
		return new UserRole(doc.getUser() != null ? doc.getUser().toHexString() : null, doc.getRoleName());
	}

	private static OrganizationDocument.UserRoleSubDocument toDocUserRole(UserRole role) {
		return OrganizationDocument.UserRoleSubDocument.builder()
				.user(toObjectIdOrNull(role.getUserId()))
				.roleName(role.getRoleName())
				.build();
	}

	private static Account toDomainAccount(OrganizationDocument.AccountSubDocument doc) {
		return Account.builder()
				.id(doc.getId() != null ? doc.getId().toHexString() : null)
				.name(doc.getName())
				.description(doc.getDescription())
				.type(parseAccountType(doc.getType()))
				.available(doc.getAvailable())
				.tags(doc.getTags() != null ? new ArrayList<>(doc.getTags()) : new ArrayList<>())
				.createdAt(doc.getCreatedAt())
				.updatedAt(doc.getUpdatedAt())
				.accountConfig(toDomainAccountConfig(doc.getAccountConfig()))
				.rules(doc.getRules() != null
						? new ArrayList<>(doc.getRules().stream().map(OrganizationDocumentMapper::toDomainRule).toList())
						: new ArrayList<>())
				.goal(doc.getGoal())
				.asset(doc.getAsset())
				.currentPrice(doc.getCurrentPrice())
				.averageCost(doc.getAverageCost())
				.currentDebt(doc.getCurrentDebt())
				.creditLimit(doc.getCreditLimit())
				.build();
	}

	private static OrganizationDocument.AccountSubDocument toDocAccount(Account acc) {
		ObjectId accountId = (acc.getId() != null && ObjectId.isValid(acc.getId()))
				? new ObjectId(acc.getId())
				: new ObjectId();
		return OrganizationDocument.AccountSubDocument.builder()
				.id(accountId)
				.name(acc.getName())
				.description(acc.getDescription())
				.type(acc.getType() != null ? acc.getType().name() : null)
				.available(acc.getAvailable())
				.tags(acc.getTags() != null ? new ArrayList<>(acc.getTags()) : new ArrayList<>())
				.createdAt(acc.getCreatedAt())
				.updatedAt(acc.getUpdatedAt())
				.accountConfig(toDocAccountConfig(acc.getAccountConfig()))
				.rules(acc.getRules() != null
						? new ArrayList<>(acc.getRules().stream().map(OrganizationDocumentMapper::toDocRule).toList())
						: new ArrayList<>())
				.goal(acc.getGoal())
				.asset(acc.getAsset())
				.currentPrice(acc.getCurrentPrice())
				.averageCost(acc.getAverageCost())
				.currentDebt(acc.getCurrentDebt())
				.creditLimit(acc.getCreditLimit())
				.build();
	}

	private static AccountConfig toDomainAccountConfig(OrganizationDocument.AccountConfigSubDocument doc) {
		if (doc == null) {
			return null;
		}
		return AccountConfig.builder()
				.color(doc.getColor())
				.icon(doc.getIcon())
				.visible(doc.getVisible())
				.image(doc.getImage())
				.includedInNetSum(doc.getIncludedInNetSum())
				.group(doc.getGroup())
				.build();
	}

	private static OrganizationDocument.AccountConfigSubDocument toDocAccountConfig(AccountConfig cfg) {
		if (cfg == null) {
			return null;
		}
		return OrganizationDocument.AccountConfigSubDocument.builder()
				.color(cfg.getColor())
				.icon(cfg.getIcon())
				.visible(cfg.getVisible())
				.image(cfg.getImage())
				.includedInNetSum(cfg.getIncludedInNetSum())
				.group(cfg.getGroup())
				.build();
	}

	private static OrganizationConfig toDomainConfig(OrganizationDocument.OrganizationConfigSubDocument doc) {
		if (doc == null) {
			return null;
		}
		return OrganizationConfig.builder()
				.roles(doc.getRoles() != null
						? new ArrayList<>(doc.getRoles().stream().map(OrganizationDocumentMapper::toDomainRole).toList())
						: new ArrayList<>())
				.rules(doc.getRules() != null
						? new ArrayList<>(doc.getRules().stream().map(OrganizationDocumentMapper::toDomainRule).toList())
						: new ArrayList<>())
				.transactionCategories(doc.getTransactionCategories() != null
						? new ArrayList<>(doc.getTransactionCategories().stream()
								.map(c -> new TransactionCategory(c.getName(), c.getColor(), c.getIcon(), c.getType()))
								.toList())
						: new ArrayList<>())
				.build();
	}

	private static OrganizationDocument.OrganizationConfigSubDocument toDocConfig(OrganizationConfig cfg) {
		if (cfg == null) {
			return null;
		}
		return OrganizationDocument.OrganizationConfigSubDocument.builder()
				.roles(cfg.getRoles() != null
						? new ArrayList<>(cfg.getRoles().stream().map(OrganizationDocumentMapper::toDocRole).toList())
						: new ArrayList<>())
				.rules(cfg.getRules() != null
						? new ArrayList<>(cfg.getRules().stream().map(OrganizationDocumentMapper::toDocRule).toList())
						: new ArrayList<>())
				.transactionCategories(cfg.getTransactionCategories() != null
						? new ArrayList<>(cfg.getTransactionCategories().stream()
								.map(c -> OrganizationDocument.TransactionCategorySubDocument.builder()
										.name(c.getName()).color(c.getColor()).icon(c.getIcon()).type(c.getType()).build())
								.toList())
						: new ArrayList<>())
				.build();
	}

	private static Role toDomainRole(OrganizationDocument.RoleSubDocument doc) {
		Permissions perms = null;
		if (doc.getPermissions() != null) {
			OrganizationDocument.PermissionsSubDocument p = doc.getPermissions();
			perms = Permissions.builder()
					.createAccounts(p.getCreateAccounts())
					.createTransactions(p.getCreateTransactions())
					.createRules(p.getCreateRules())
					.addMembers(p.getAddMembers())
					.editOrganization(p.getEditOrganization())
					.editAccounts(p.getEditAccounts())
					.editTransactions(p.getEditTransactions())
					.editRules(p.getEditRules())
					.editUserRoles(p.getEditUserRoles())
					.viewAccounts(p.getViewAccounts())
					.viewTransactions(p.getViewTransactions())
					.viewRules(p.getViewRules())
					.viewUserRoles(p.getViewUserRoles())
					.deleteOrganization(p.getDeleteOrganization())
					.deleteAccounts(p.getDeleteAccounts())
					.deleteTransactions(p.getDeleteTransactions())
					.deleteRules(p.getDeleteRules())
					.removeUsers(p.getRemoveUsers())
					.build();
		}
		return new Role(doc.getName(), doc.getDescription(), perms);
	}

	private static OrganizationDocument.RoleSubDocument toDocRole(Role role) {
		OrganizationDocument.PermissionsSubDocument perms = null;
		if (role.getPermissions() != null) {
			Permissions p = role.getPermissions();
			perms = OrganizationDocument.PermissionsSubDocument.builder()
					.createAccounts(p.getCreateAccounts())
					.createTransactions(p.getCreateTransactions())
					.createRules(p.getCreateRules())
					.addMembers(p.getAddMembers())
					.editOrganization(p.getEditOrganization())
					.editAccounts(p.getEditAccounts())
					.editTransactions(p.getEditTransactions())
					.editRules(p.getEditRules())
					.editUserRoles(p.getEditUserRoles())
					.viewAccounts(p.getViewAccounts())
					.viewTransactions(p.getViewTransactions())
					.viewRules(p.getViewRules())
					.viewUserRoles(p.getViewUserRoles())
					.deleteOrganization(p.getDeleteOrganization())
					.deleteAccounts(p.getDeleteAccounts())
					.deleteTransactions(p.getDeleteTransactions())
					.deleteRules(p.getDeleteRules())
					.removeUsers(p.getRemoveUsers())
					.build();
		}
		return OrganizationDocument.RoleSubDocument.builder()
				.name(role.getName())
				.description(role.getDescription())
				.permissions(perms)
				.build();
	}

	private static Rule toDomainRule(OrganizationDocument.RuleSubDocument doc) {
		RuleConfig rc = null;
		if (doc.getRuleConfig() != null) {
			OrganizationDocument.RuleConfigSubDocument d = doc.getRuleConfig();
			rc = RuleConfig.builder()
					.type(d.getType())
					.automatic(d.getAutomatic())
					.fromAccounts(toDomainAllocations(d.getFromAccounts()))
					.toAccounts(toDomainAllocations(d.getToAccounts()))
					.totalAmount(d.getTotalAmount())
					.transactionCategories(d.getTransactionCategories() != null ? new ArrayList<>(d.getTransactionCategories()) : new ArrayList<>())
					.initialDate(d.getInitialDate())
					.periodicity(d.getPeriodicity() != null ? new Periodicity(d.getPeriodicity().getAmount(), d.getPeriodicity().getPeriod()) : null)
					.build();
		}
		return Rule.builder()
				.id(doc.getId())
				.name(doc.getName())
				.description(doc.getDescription())
				.ruleConfig(rc)
				.createdAt(doc.getCreatedAt())
				.updatedAt(doc.getUpdatedAt())
				.tags(doc.getTags() != null ? new ArrayList<>(doc.getTags()) : new ArrayList<>())
				.build();
	}

	private static OrganizationDocument.RuleSubDocument toDocRule(Rule rule) {
		OrganizationDocument.RuleConfigSubDocument rc = null;
		if (rule.getRuleConfig() != null) {
			RuleConfig d = rule.getRuleConfig();
			rc = OrganizationDocument.RuleConfigSubDocument.builder()
					.type(d.getType())
					.automatic(d.getAutomatic())
					.fromAccounts(toDocAllocations(d.getFromAccounts()))
					.toAccounts(toDocAllocations(d.getToAccounts()))
					.totalAmount(d.getTotalAmount())
					.transactionCategories(d.getTransactionCategories() != null ? new ArrayList<>(d.getTransactionCategories()) : new ArrayList<>())
					.initialDate(d.getInitialDate())
					.periodicity(d.getPeriodicity() != null
							? OrganizationDocument.PeriodicitySubDocument.builder()
									.amount(d.getPeriodicity().getAmount())
									.period(d.getPeriodicity().getPeriod())
									.build()
							: null)
					.build();
		}
		return OrganizationDocument.RuleSubDocument.builder()
				.id(rule.getId())
				.name(rule.getName())
				.description(rule.getDescription())
				.ruleConfig(rc)
				.createdAt(rule.getCreatedAt())
				.updatedAt(rule.getUpdatedAt())
				.tags(rule.getTags() != null ? new ArrayList<>(rule.getTags()) : new ArrayList<>())
				.build();
	}

	private static List<AccountAllocation> toDomainAllocations(List<TransactionDocument.AccountAllocationSubDocument> list) {
		if (list == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(list.stream()
				.map(a -> new AccountAllocation(a.getAccount() != null ? a.getAccount().toHexString() : null, a.getAmount()))
				.toList());
	}

	private static List<TransactionDocument.AccountAllocationSubDocument> toDocAllocations(List<AccountAllocation> list) {
		if (list == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(list.stream()
				.map(a -> TransactionDocument.AccountAllocationSubDocument.builder()
						.account(toObjectIdOrNull(a.getAccountId()))
						.amount(a.getAmount())
						.build())
				.toList());
	}

	private static AccountType parseAccountType(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return AccountType.valueOf(raw);
		} catch (IllegalArgumentException _) {
			return AccountType.fromValue(raw);
		}
	}

	private static ObjectId toObjectIdOrNull(String id) {
		return (id != null && ObjectId.isValid(id)) ? new ObjectId(id) : null;
	}
}
