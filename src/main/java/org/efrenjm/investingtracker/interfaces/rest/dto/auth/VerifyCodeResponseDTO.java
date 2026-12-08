package org.efrenjm.investingtracker.interfaces.rest.dto.auth;

import org.efrenjm.investingtracker.domain.model.user.User;

public record VerifyCodeResponseDTO(
		String userId,
		String email,
		String phone
) {
	public static VerifyCodeResponseDTO from(User user) {
		return new VerifyCodeResponseDTO(
				user.getId(),
				user.getEmail(),
				user.getPhoneNumber()
		);
	}
}
