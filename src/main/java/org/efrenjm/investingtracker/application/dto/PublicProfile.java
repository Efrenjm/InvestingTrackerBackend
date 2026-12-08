package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.user.User;

public record PublicProfile(
		String id,
		String email,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
	public static PublicProfile from(User user) {
		return new PublicProfile(
				user.getId(),
				user.getEmail(),
				user.getFirstName(),
				user.getMiddleName(),
				user.getLastName(),
				user.getProfilePicture()
		);
	}
}
