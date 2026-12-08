package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import org.efrenjm.investingtracker.domain.model.user.User;

public record RegisterResponseDTO(
		String userId,
		String email,
		String phone
) {
	public static RegisterResponseDTO from(User user) {
		return new RegisterResponseDTO(
				user.getId(),
				user.getUpdateEmailRequest(),
				user.getUpdatePhoneRequest()
		);
	}
}
