package org.efrenjm.investingtracker.interfaces.rest.dto.user;

import org.efrenjm.investingtracker.application.dto.UserProfileResult;

public record ProfileResponseDTO(
		String id,
		String email,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
	public static ProfileResponseDTO from(UserProfileResult result) {
		return new ProfileResponseDTO(
				result.id(),
				result.email(),
				result.firstName(),
				result.middleName(),
				result.lastName(),
				result.profilePicture()
		);
	}
}
