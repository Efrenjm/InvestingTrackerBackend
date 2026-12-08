package org.efrenjm.investingtracker.application.dto;

import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.organization.UserRole;

import java.util.List;

public record OrganizationSummary(
		String id,
		String name,
		String description,
		List<UserRole> members
) {
	public static OrganizationSummary from(Organization organization) {
		return new OrganizationSummary(
				organization.getId(),
				organization.getName(),
				organization.getDescription(),
				organization.getMembers()
		);
	}
}
