package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.domain.model.user.CodeUsage;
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
				.username(doc.getUsername())
				.email(doc.getEmail())
				.phoneNumber(doc.getPhoneNumber())
				.updateEmailRequest(doc.getUpdateEmailRequest())
				.updatePhoneRequest(doc.getUpdatePhoneRequest())
				.password(doc.getPassword())
				.active(doc.isActive())
				.verificationCode(doc.getVerificationCode())
				.codeExpiration(doc.getCodeExpiration())
				.codeUsage(parseCodeUsage(doc.getCodeUsage()))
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
				.username(domain.getUsername())
				.email(domain.getEmail())
				.phoneNumber(domain.getPhoneNumber())
				.updateEmailRequest(domain.getUpdateEmailRequest())
				.updatePhoneRequest(domain.getUpdatePhoneRequest())
				.password(domain.getPassword())
				.active(domain.isActive())
				.verificationCode(domain.getVerificationCode())
				.codeExpiration(domain.getCodeExpiration())
				.codeUsage(domain.getCodeUsage() != null ? domain.getCodeUsage().name() : null)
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

	private static CodeUsage parseCodeUsage(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return CodeUsage.valueOf(raw);
		} catch (IllegalArgumentException _) {
			return CodeUsage.fromValue(raw);
		}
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
