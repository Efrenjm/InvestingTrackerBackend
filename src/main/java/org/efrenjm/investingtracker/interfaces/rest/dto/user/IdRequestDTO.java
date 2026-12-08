package org.efrenjm.investingtracker.interfaces.rest.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IdRequestDTO {
	@NotBlank(message = "id is required")
	private String id;
}
