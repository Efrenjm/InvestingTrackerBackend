package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString
public class Organization {
	private String id;
	private String name;
	private String description;
	@Builder.Default
	private List<UserRole> members = new ArrayList<>();
	private String createdBy;
	private Instant createdAt;
	private Instant updatedAt;
	@Builder.Default
	private List<Account> accounts = new ArrayList<>();
	private OrganizationConfig configuration;

	public boolean hasMember(String userId) {
		if (userId == null || this.members == null) {
			return false;
		}
		return this.members.stream().anyMatch(m -> userId.equals(m.getUserId()));
	}

	public void addMember(String userId, String roleName) {
		if (userId == null || userId.isBlank()) {
			throw new DomainValidationException("User id cannot be blank");
		}
		if (this.members == null) {
			this.members = new ArrayList<>();
		} else if (!(this.members instanceof ArrayList)) {
			this.members = new ArrayList<>(this.members);
		}
		if (!hasMember(userId)) {
			this.members.add(new UserRole(userId, roleName));
		}
	}

	public void removeMember(String userId) {
		if (this.members == null) {
			this.members = new ArrayList<>();
			return;
		}
		if (!(this.members instanceof ArrayList)) {
			this.members = new ArrayList<>(this.members);
		}
		this.members.removeIf(m -> userId.equals(m.getUserId()));
	}

	public void addAccount(Account account) {
		if (account == null) {
			throw new DomainValidationException("Account cannot be null");
		}
		if (this.accounts == null) {
			this.accounts = new ArrayList<>();
		} else if (!(this.accounts instanceof ArrayList)) {
			this.accounts = new ArrayList<>(this.accounts);
		}
		this.accounts.add(account);
	}

	public Optional<Account> findAccountById(String accountId) {
		if (accountId == null || this.accounts == null) {
			return Optional.empty();
		}
		return this.accounts.stream()
				.filter(acc -> accountId.equals(acc.getId()))
				.findFirst();
	}

	public boolean removeAccount(String accountId) {
		if (accountId == null || this.accounts == null) {
			return false;
		}
		if (!(this.accounts instanceof ArrayList)) {
			this.accounts = new ArrayList<>(this.accounts);
		}
		return this.accounts.removeIf(acc -> accountId.equals(acc.getId()));
	}
}
