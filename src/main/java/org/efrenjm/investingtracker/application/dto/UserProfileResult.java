package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.user.User;

public record UserProfileResult(
		String id,
		String email,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
	public static UserProfileResult from(User user) {
		return new UserProfileResult(
				user.getId(),
				user.getEmail(),
				user.getFirstName(),
				user.getMiddleName(),
				user.getLastName(),
				user.getProfilePicture()
		);
	}
}
