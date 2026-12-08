package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.UserDocument;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class UserDocumentMapper {
	private UserDocumentMapper() {
	}

	public static User toDomain(UserDocument doc) {
		if (doc == null) {
			return null;
		}
		return User.builder()
				.id(doc.getId() != null ? doc.getId().toHexString() : null)
				.email(doc.getEmail())
				.updateEmailRequest(doc.getUpdateEmailRequest())
				.password(doc.getPassword())
				.active(doc.isActive())
				.verificationCode(doc.getVerificationCode())
				.codeExpiration(doc.getCodeExpiration())
				.verificationAttempts(doc.getVerificationAttempts())
				.lastCodeSentAt(doc.getLastCodeSentAt())
				.tokenVersion(doc.getTokenVersion())
				.roles(doc.getRoles() != null ? new HashSet<>(doc.getRoles()) : new HashSet<>())
				.firstName(doc.getFirstName())
				.middleName(doc.getMiddleName())
				.lastName(doc.getLastName())
				.profilePicture(doc.getProfilePicture())
				.organizationIds(toHexList(doc.getOrganizations()))
				.friendIds(toHexList(doc.getFriends()))
				.createdAt(doc.getCreatedAt())
				.updatedAt(doc.getUpdatedAt())
				.lastLogin(doc.getLastLogin())
				.build();
	}

	public static UserDocument toDocument(User domain) {
		if (domain == null) {
			return null;
		}
		return UserDocument.builder()
				.id(toObjectIdOrNull(domain.getId()))
				.email(domain.getEmail())
				.updateEmailRequest(domain.getUpdateEmailRequest())
				.password(domain.getPassword())
				.active(domain.isActive())
				.verificationCode(domain.getVerificationCode())
				.codeExpiration(domain.getCodeExpiration())
				.verificationAttempts(domain.getVerificationAttempts())
				.lastCodeSentAt(domain.getLastCodeSentAt())
				.tokenVersion(domain.getTokenVersion())
				.roles(domain.getRoles() != null ? new HashSet<>(domain.getRoles()) : new HashSet<>())
				.firstName(domain.getFirstName())
				.middleName(domain.getMiddleName())
				.lastName(domain.getLastName())
				.profilePicture(domain.getProfilePicture())
				.organizations(toObjectIdList(domain.getOrganizationIds()))
				.friends(toObjectIdList(domain.getFriendIds()))
				.createdAt(domain.getCreatedAt())
				.updatedAt(domain.getUpdatedAt())
				.lastLogin(domain.getLastLogin())
				.build();
	}

	private static List<String> toHexList(List<ObjectId> ids) {
		if (ids == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(ids.stream().map(ObjectId::toHexString).toList());
	}

	private static List<ObjectId> toObjectIdList(List<String> ids) {
		if (ids == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(ids.stream()
				.filter(id -> id != null && ObjectId.isValid(id))
				.map(ObjectId::new)
				.toList());
	}

	private static ObjectId toObjectIdOrNull(String id) {
		return (id != null && ObjectId.isValid(id)) ? new ObjectId(id) : null;
	}
}
