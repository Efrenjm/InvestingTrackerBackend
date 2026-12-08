package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@ToString
public class AccountConfig {
	private String color;
	private String icon;
	private Boolean visible;
	private String image;
	private Boolean includedInNetSum;
	private String group;
}
