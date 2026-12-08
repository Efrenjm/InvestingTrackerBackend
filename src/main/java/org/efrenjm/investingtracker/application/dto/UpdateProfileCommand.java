package org.efrenjm.investingtracker.application.dto;

public record UpdateProfileCommand(
		String username,
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
}
