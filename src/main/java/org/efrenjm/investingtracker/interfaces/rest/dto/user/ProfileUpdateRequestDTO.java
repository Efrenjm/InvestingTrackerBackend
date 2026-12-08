package org.efrenjm.investingtracker.interfaces.rest.dto.user;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.efrenjm.investingtracker.application.dto.UpdateProfileCommand;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProfileUpdateRequestDTO {
	private String username;
	private String firstName;
	private String middleName;
	private String lastName;
	private String profilePicture;

	public UpdateProfileCommand toCommand() {
		return new UpdateProfileCommand(username, firstName, middleName, lastName, profilePicture);
	}
}
