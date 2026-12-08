package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@Document(collection = "users")
public class UserDocument {
	@Id
	@Field("_id")
	private ObjectId id;

	private String username;
	private String email;

	@Field("phone_number")
	private String phoneNumber;

	@Field("update_email_request")
	private String updateEmailRequest;

	@Field("update_phone_request")
	private String updatePhoneRequest;

	private String password;
	private boolean active;
	private String verificationCode;
	private Instant codeExpiration;
	private String codeUsage;

	@Builder.Default
	private Set<String> roles = new HashSet<>();

	@Field("first_name")
	private String firstName;

	@Field("middle_name")
	private String middleName;

	@Field("last_name")
	private String lastName;

	@Field("profile_picture")
	private String profilePicture;

	private List<ObjectId> organizations;

	@Field("created_at")
	private Instant createdAt;

	@Field("updated_at")
	private Instant updatedAt;

	@Field("last_login")
	private Instant lastLogin;

	private List<ObjectId> friends;
}
