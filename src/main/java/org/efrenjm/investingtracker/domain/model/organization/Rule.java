package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString
public class Rule {
	private String id;
	private String name;
	private String description;
	private RuleConfig ruleConfig;
	private Instant createdAt;
	private Instant updatedAt;
	@Builder.Default
	private List<String> tags = new ArrayList<>();
}
