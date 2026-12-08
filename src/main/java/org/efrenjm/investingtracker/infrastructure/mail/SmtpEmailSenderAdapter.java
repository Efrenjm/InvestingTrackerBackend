package org.efrenjm.investingtracker.infrastructure.mail;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.out.EmailSenderPort;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@RequiredArgsConstructor
public class SmtpEmailSenderAdapter implements EmailSenderPort {
	private final JavaMailSender mailSender;

	@Override
	public Mono<Void> sendVerificationEmail(String toEmail, String code) {
		return Mono.fromRunnable(() -> {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setTo(toEmail);
			message.setSubject("Please verify your email address");
			message.setText("Use the following code to verify your email: " + code);
			mailSender.send(message);
		}).subscribeOn(Schedulers.boundedElastic()).then();
	}

	@Override
	public Mono<Void> sendExistingAccountNotification(String toEmail) {
		return Mono.fromRunnable(() -> {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setTo(toEmail);
			message.setSubject("Account registration attempt");
			message.setText("Someone attempted to register an account with this email address. If this was you, please sign in to your existing account.");
			mailSender.send(message);
		}).subscribeOn(Schedulers.boundedElastic()).then();
	}
}
