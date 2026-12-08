package org.efrenjm.investingtracker.application.port.out;

import reactor.core.publisher.Mono;

public interface EmailSenderPort {
	Mono<Void> sendVerificationEmail(String toEmail, String code);

	Mono<Void> sendExistingAccountNotification(String toEmail);
}
