package org.efrenjm.investingtracker.application.service;

import org.efrenjm.investingtracker.application.port.out.*;
import org.efrenjm.investingtracker.domain.exception.AuthenticationDomainException;
import org.efrenjm.investingtracker.domain.exception.AuthorizationDomainException;
import org.efrenjm.investingtracker.domain.exception.ResourceConflictException;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

	@Mock
	private UserRepositoryPort userRepositoryPort;
	@Mock
	private OrganizationRepositoryPort organizationRepositoryPort;
	@Mock
	private PasswordEncoderPort passwordEncoderPort;
	@Mock
	private TokenProviderPort tokenProviderPort;
	@Mock
	private EmailSenderPort emailSenderPort;
	@Mock
	private TransactionalPort transactionalPort;

	private AuthenticationService authenticationService;

	@BeforeEach
	void setUp() {
		authenticationService = new AuthenticationService(
				userRepositoryPort,
				organizationRepositoryPort,
				passwordEncoderPort,
				tokenProviderPort,
				emailSenderPort,
				transactionalPort
		);
	}

	@Test
	void loginSucceedsForActiveUserWithValidPassword() {
		User user = User.builder()
				.id("u1")
				.email("test@example.com")
				.password("encoded")
				.active(true)
				.build();

		when(userRepositoryPort.findByEmail("test@example.com")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("secret", "encoded")).thenReturn(true);
		when(userRepositoryPort.save(any(User.class))).thenReturn(Mono.just(user));
		when(tokenProviderPort.generateToken("u1")).thenReturn("jwt-token");

		StepVerifier.create(authenticationService.login("  Test@Example.COM ", "secret"))
				.expectNext("jwt-token")
				.verifyComplete();
	}

	@Test
	void loginRejectsInactiveUserWithAuthorizationException() {
		User user = User.builder()
				.id("u1")
				.email("test@example.com")
				.password("encoded")
				.active(false)
				.build();

		when(userRepositoryPort.findByEmail("test@example.com")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("secret", "encoded")).thenReturn(true);

		StepVerifier.create(authenticationService.login("test@example.com", "secret"))
				.expectError(AuthorizationDomainException.class)
				.verify();
	}

	@Test
	void loginRejectsWrongPassword() {
		User user = User.builder()
				.id("u1")
				.email("test@example.com")
				.password("encoded")
				.active(true)
				.build();

		when(userRepositoryPort.findByEmail("test@example.com")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("wrong", "encoded")).thenReturn(false);

		StepVerifier.create(authenticationService.login("test@example.com", "wrong"))
				.expectError(AuthenticationDomainException.class)
				.verify();
	}

	@Test
	void registerSavesUserAndSendsVerificationEmail() {
		when(userRepositoryPort.existsByEmail("new@example.com")).thenReturn(Mono.just(false));
		when(userRepositoryPort.findAllByPendingEmail("new@example.com")).thenReturn(Flux.empty());
		when(passwordEncoderPort.encode("Pass123!")).thenReturn("hashed");
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId("u-new");
			return Mono.just(u);
		});
		when(emailSenderPort.sendVerificationEmail(eq("new@example.com"), anyString())).thenReturn(Mono.empty());

		StepVerifier.create(authenticationService.register("  NEW@Example.com ", "Pass123!"))
				.expectNextMatches(u -> "u-new".equals(u.getId())
						&& "new@example.com".equals(u.getUpdateEmailRequest())
						&& !u.isActive()
						&& u.getVerificationCode() != null)
				.verifyComplete();

		verify(emailSenderPort).sendVerificationEmail(eq("new@example.com"), anyString());
	}

	@Test
	void registerFailsWhenEmailAlreadyExists() {
		when(userRepositoryPort.existsByEmail("dup@example.com")).thenReturn(Mono.just(true));

		StepVerifier.create(authenticationService.register("dup@example.com", "Pass123!"))
				.expectError(ResourceConflictException.class)
				.verify();
	}

	@Test
	void verifyCodeCompletesNewUserRegistrationInTransaction() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("ABC123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.active(false)
				.build();

		Organization savedOrg = Organization.builder().id("org-1").name("Personal").build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.existsByEmail("alice@example.com")).thenReturn(Mono.just(false));
		when(organizationRepositoryPort.save(any(Organization.class))).thenReturn(Mono.just(savedOrg));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
		when(transactionalPort.executeInTransaction(any())).thenAnswer(inv -> inv.getArgument(0));

		StepVerifier.create(authenticationService.verifyCode("u1", "ABC123"))
				.expectNextMatches(u -> u.isActive()
						&& "alice@example.com".equals(u.getEmail())
						&& u.getOrganizationIds().contains("org-1"))
				.verifyComplete();
	}

	@Test
	void verifyCodeRejectsDuplicateEmailBeforeCompletingRegistration() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("ABC123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.active(false)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.existsByEmail("alice@example.com")).thenReturn(Mono.just(true));

		StepVerifier.create(authenticationService.verifyCode("u1", "ABC123"))
				.expectError(ResourceConflictException.class)
				.verify();

		verify(organizationRepositoryPort, never()).save(any());
		verify(userRepositoryPort, never()).save(any());
	}

	@Test
	void verifyCodeRejectsDuplicateEmailBeforeCompletingEmailUpdate() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.email("old@example.com")
				.updateEmailRequest("taken@example.com")
				.verificationCode("ABC123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.active(true)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.existsByEmail("taken@example.com")).thenReturn(Mono.just(true));

		StepVerifier.create(authenticationService.verifyCode("u1", "ABC123"))
				.expectError(ResourceConflictException.class)
				.verify();

		verify(userRepositoryPort, never()).save(any());
	}

	@Test
	void requestEmailUpdateAllowsReplacingOwnPendingRequest() {
		User user = User.builder()
				.id("u1")
				.email("old@example.com")
				.updateEmailRequest("typo@example.com")
				.active(true)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.existsByEmail("fixed@example.com")).thenReturn(Mono.just(false));
		when(userRepositoryPort.findAllByPendingEmail("fixed@example.com")).thenReturn(Flux.empty());
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
		when(emailSenderPort.sendVerificationEmail(eq("fixed@example.com"), anyString())).thenReturn(Mono.empty());

		StepVerifier.create(authenticationService.requestEmailUpdate("u1", " Fixed@Example.com "))
				.verifyComplete();

		verify(emailSenderPort).sendVerificationEmail(eq("fixed@example.com"), anyString());
	}
}
