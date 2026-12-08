package org.efrenjm.investingtracker.domain.model.user;

import lombok.*;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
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
	public static final int MAX_VERIFICATION_ATTEMPTS = 5;

	private String id;
	private String email;
	private String updateEmailRequest;
	private String password;
	@Builder.Default
	private boolean active = false;
	private String verificationCode;
	private Instant codeExpiration;
	@Builder.Default
	private int verificationAttempts = 0;
	private Instant lastCodeSentAt;
	@Builder.Default
	private long tokenVersion = 0L;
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
		return email == null;
	}

	public boolean hasPendingVerification() {
		return this.updateEmailRequest != null && !this.updateEmailRequest.isBlank();
	}

	public void assignVerificationRequest(String codeHash, Instant expiration, Instant now) {
		this.verificationCode = codeHash;
		this.codeExpiration = expiration;
		this.verificationAttempts = 0;
		this.lastCodeSentAt = now;
		this.updatedAt = now;
	}

	public boolean hasMatchingCode(String codeHash) {
		if (this.verificationCode == null || codeHash == null) {
			return false;
		}
		return MessageDigest.isEqual(
				this.verificationCode.getBytes(StandardCharsets.UTF_8),
				codeHash.getBytes(StandardCharsets.UTF_8)
		);
	}

	public boolean isVerificationExpired(Instant now) {
		return this.codeExpiration == null || this.codeExpiration.isBefore(now);
	}

	public boolean isCodeResendInCooldown(Instant now, Duration cooldown) {
		return this.lastCodeSentAt != null && this.lastCodeSentAt.plus(cooldown).isAfter(now);
	}

	public boolean recordFailedVerificationAttempt(Instant now) {
		this.verificationAttempts++;
		this.updatedAt = now;
		if (this.verificationAttempts >= MAX_VERIFICATION_ATTEMPTS) {
			clearVerificationRequest();
			return true;
		}
		return false;
	}

	public void revokeSessions(Instant now) {
		this.tokenVersion++;
		this.updatedAt = now;
	}

	public void applyVerifiedCode(Instant now) {
		if (this.updateEmailRequest == null || this.updateEmailRequest.isBlank()) {
			throw new DomainValidationException("No pending email verification found");
		}
		this.email = this.updateEmailRequest;
		this.updateEmailRequest = null;
		this.lastCodeSentAt = null;
		clearVerificationRequest();
		this.updatedAt = now;
	}

	public void clearVerificationRequest() {
		this.verificationCode = null;
		this.codeExpiration = null;
		this.verificationAttempts = 0;
	}

	public void clearPendingCredentialUpdates() {
		this.updateEmailRequest = null;
		this.lastCodeSentAt = null;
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
