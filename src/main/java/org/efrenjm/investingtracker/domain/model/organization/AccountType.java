package org.efrenjm.investingtracker.domain.model.organization;

import lombok.Getter;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;

@Getter
public enum AccountType {
	DEBIT("debit"),
	CREDIT("credit"),
	ASSET("asset");

	private final String value;

	AccountType(String value) {
		this.value = value;
	}

	public static AccountType fromValue(String value) {
		if (value == null) {
			throw new DomainValidationException("Invalid AccountType value: null");
		}
		for (AccountType type : AccountType.values()) {
			if (type.value.equalsIgnoreCase(value)) {
				return type;
			}
		}
		throw new DomainValidationException("Invalid AccountType value: " + value);
	}
}
