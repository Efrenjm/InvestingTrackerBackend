package org.efrenjm.investingtracker.application.dto;

public record UpdateProfileCommand(
		String firstName,
		String middleName,
		String lastName,
		String profilePicture
) {
}
