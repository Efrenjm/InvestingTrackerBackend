package org.efrenjm.investingtracker.domain.model.organization;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString
public class Periodicity {
	private int amount;
	private String period;
}
