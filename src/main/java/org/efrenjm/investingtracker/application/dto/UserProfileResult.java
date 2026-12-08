package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.user.User;

public record UserProfileResult(
		String id,
		String username,
		String email,
		String phoneNumber,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
	public static UserProfileResult from(User user) {
		return new UserProfileResult(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getPhoneNumber(),
				user.getFirstName(),
				user.getMiddleName(),
				user.getLastName(),
				user.getProfilePicture()
		);
	}
}
