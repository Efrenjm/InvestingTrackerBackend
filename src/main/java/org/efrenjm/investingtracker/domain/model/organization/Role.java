package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString
public class Role {
	private String name;
	private String description;
	private Permissions permissions;
}
