package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePhoneRequestDTO {
	@NotBlank(message = "Phone cannot be empty")
	@Pattern(regexp = "^[+]?\\d{10,15}$", message = "Phone must be a valid format")
	private String phone;
}
