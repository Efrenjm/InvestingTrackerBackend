package org.efrenjm.investingtracker.infrastructure.config;

import org.efrenjm.investingtracker.application.port.in.AccountManagementUseCase;
import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.application.port.in.UserManagementUseCase;
import org.efrenjm.investingtracker.application.port.out.*;
import org.efrenjm.investingtracker.application.service.AccountManagementService;
import org.efrenjm.investingtracker.application.service.AuthenticationService;
import org.efrenjm.investingtracker.application.service.UserManagementService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

	@Bean
	public AuthUseCase authUseCase(
			UserRepositoryPort userRepositoryPort,
			OrganizationRepositoryPort organizationRepositoryPort,
			PasswordEncoderPort passwordEncoderPort,
			TokenProviderPort tokenProviderPort,
			EmailSenderPort emailSenderPort,
			TransactionalPort transactionalPort,
			VerificationCodeHasherPort verificationCodeHasherPort
	) {
		return new AuthenticationService(
				userRepositoryPort,
				organizationRepositoryPort,
				passwordEncoderPort,
				tokenProviderPort,
				emailSenderPort,
				transactionalPort,
				verificationCodeHasherPort
		);
	}

	@Bean
	public UserManagementUseCase userManagementUseCase(
			UserRepositoryPort userRepositoryPort,
			OrganizationRepositoryPort organizationRepositoryPort,
			TransactionalPort transactionalPort
	) {
		return new UserManagementService(
				userRepositoryPort,
				organizationRepositoryPort,
				transactionalPort
		);
	}

	@Bean
	public AccountManagementUseCase accountManagementUseCase(
			UserRepositoryPort userRepositoryPort,
			OrganizationRepositoryPort organizationRepositoryPort
	) {
		return new AccountManagementService(
				userRepositoryPort,
				organizationRepositoryPort
		);
	}
}
