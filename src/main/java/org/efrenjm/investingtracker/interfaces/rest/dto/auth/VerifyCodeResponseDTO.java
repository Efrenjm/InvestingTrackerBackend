package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import org.efrenjm.investingtracker.domain.model.user.User;

public record VerifyCodeResponseDTO(
		String userId,
		String email
) {
	public static VerifyCodeResponseDTO from(User user) {
		return new VerifyCodeResponseDTO(
				user.getId(),
				user.getEmail()
		);
	}
}
