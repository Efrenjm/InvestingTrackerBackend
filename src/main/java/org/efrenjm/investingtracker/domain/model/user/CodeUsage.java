package org.efrenjm.investingtracker.domain.model.user;

import lombok.Getter;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;

@Getter
public enum CodeUsage {
	EMAIL_VERIFICATION("email-verification"),
	PHONE_VERIFICATION("phone-verification");

	private final String value;

	CodeUsage(String value) {
		this.value = value;
	}

	public static CodeUsage fromValue(String value) {
		if (value == null) {
			throw new DomainValidationException("Invalid CodeUsage value: null");
		}
		for (CodeUsage usage : CodeUsage.values()) {
			if (usage.value.equalsIgnoreCase(value)) {
				return usage;
			}
		}
		throw new DomainValidationException("Invalid CodeUsage value: " + value);
	}
}
