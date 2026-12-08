package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.efrenjm.investingtracker.interfaces.rest.sanitization.Trimmed;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequestDTO {
	@Trimmed
	@NotBlank(message = "Email cannot be empty")
	@Email(message = "Email must be a valid format")
	private String email;

	@NotNull(message = "Password cannot be null")
	@NotBlank(message = "Password cannot be empty")
	@Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters long")
	@Pattern(
			regexp = "^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9\\s])(?=\\S+$).{8,72}$",
			message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character"
	)
	private String password;
}
