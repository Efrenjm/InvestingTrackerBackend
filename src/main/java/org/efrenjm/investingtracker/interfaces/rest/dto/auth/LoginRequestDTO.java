package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.efrenjm.investingtracker.interfaces.rest.sanitization.Trimmed;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDTO {
	@Trimmed
	@NotBlank(message = "Email cannot be empty")
	@Email(message = "Email must be a valid format")
	private String email;

	@NotBlank(message = "Password cannot be empty")
	private String password;
}
