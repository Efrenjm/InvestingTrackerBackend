package org.efrenjm.investingtracker.interfaces.rest.dto.user;

import org.efrenjm.investingtracker.application.dto.UserProfileResult;

public record ProfileResponseDTO(
		String id,
		String username,
		String email,
		String phoneNumber,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
	public static ProfileResponseDTO from(UserProfileResult result) {
		return new ProfileResponseDTO(
				result.id(),
				result.username(),
				result.email(),
				result.phoneNumber(),
				result.firstName(),
				result.middleName(),
				result.lastName(),
				result.profilePicture()
		);
	}
}
