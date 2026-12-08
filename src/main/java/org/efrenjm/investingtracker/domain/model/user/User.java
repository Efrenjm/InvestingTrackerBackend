package org.efrenjm.investingtracker.domain.model.user;

import lombok.*;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@ToString(exclude = {"password", "verificationCode"})
public class User {
	private String id;
	private String username;
	private String email;
	private String phoneNumber;
	private String updateEmailRequest;
	private String updatePhoneRequest;
	private String password;
	@Builder.Default
	private boolean active = false;
	private String verificationCode;
	private Instant codeExpiration;
	private CodeUsage codeUsage;
	@Builder.Default
	private Set<String> roles = new HashSet<>();
	private String firstName;
	private String middleName;
	private String lastName;
	private String profilePicture;
	@Builder.Default
	private List<String> organizationIds = new ArrayList<>();
	@Builder.Default
	private List<String> friendIds = new ArrayList<>();
	private Instant createdAt;
	private Instant updatedAt;
	private Instant lastLogin;

	public boolean isNewUser() {
		return email == null && phoneNumber == null;
	}

	public void assignVerificationRequest(String code, CodeUsage usage, Instant expiration, Instant now) {
		this.verificationCode = code;
		this.codeUsage = usage;
		this.codeExpiration = expiration;
		this.updatedAt = now;
	}

	public boolean hasMatchingCode(String code) {
		return this.verificationCode != null && this.verificationCode.equals(code);
	}

	public boolean isVerificationExpired(Instant now) {
		return this.codeExpiration == null || this.codeExpiration.isBefore(now);
	}

	public void applyVerifiedCode(Instant now) {
		if (this.codeUsage == null) {
			throw new DomainValidationException("No pending verification usage found");
		}
		if (this.codeUsage == CodeUsage.EMAIL_VERIFICATION) {
			this.email = this.updateEmailRequest;
			this.updateEmailRequest = null;
		} else if (this.codeUsage == CodeUsage.PHONE_VERIFICATION) {
			this.phoneNumber = this.updatePhoneRequest;
			this.updatePhoneRequest = null;
		} else {
			throw new DomainValidationException("Invalid CodeUsage: " + this.codeUsage);
		}
		clearVerificationRequest();
		this.updatedAt = now;
	}

	public void clearVerificationRequest() {
		this.verificationCode = null;
		this.codeExpiration = null;
		this.codeUsage = null;
	}

	public void clearPendingCredentialUpdates() {
		this.updateEmailRequest = null;
		this.updatePhoneRequest = null;
		clearVerificationRequest();
	}

	public void addFriend(String friendId) {
		if (friendId == null || friendId.isBlank()) {
			throw new DomainValidationException("Friend id cannot be blank");
		}
		if (friendId.equals(this.id)) {
			throw new DomainValidationException("User cannot add themselves as a friend");
		}
		if (this.friendIds == null) {
			this.friendIds = new ArrayList<>();
		} else if (!(this.friendIds instanceof ArrayList)) {
			this.friendIds = new ArrayList<>(this.friendIds);
		}
		if (!this.friendIds.contains(friendId)) {
			this.friendIds.add(friendId);
		}
	}

	public void removeFriend(String friendId) {
		if (this.friendIds == null) {
			this.friendIds = new ArrayList<>();
			return;
		}
		if (!(this.friendIds instanceof ArrayList)) {
			this.friendIds = new ArrayList<>(this.friendIds);
		}
		this.friendIds.removeIf(existingId -> existingId.equals(friendId));
	}

	public void addOrganization(String organizationId) {
		if (organizationId == null || organizationId.isBlank()) {
			throw new DomainValidationException("Organization id cannot be blank");
		}
		if (this.organizationIds == null) {
			this.organizationIds = new ArrayList<>();
		} else if (!(this.organizationIds instanceof ArrayList)) {
			this.organizationIds = new ArrayList<>(this.organizationIds);
		}
		if (!this.organizationIds.contains(organizationId)) {
			this.organizationIds.add(organizationId);
		}
	}

	public void removeOrganization(String organizationId) {
		if (this.organizationIds == null) {
			this.organizationIds = new ArrayList<>();
			return;
		}
		if (!(this.organizationIds instanceof ArrayList)) {
			this.organizationIds = new ArrayList<>(this.organizationIds);
		}
		this.organizationIds.removeIf(existingId -> existingId.equals(organizationId));
	}
}
