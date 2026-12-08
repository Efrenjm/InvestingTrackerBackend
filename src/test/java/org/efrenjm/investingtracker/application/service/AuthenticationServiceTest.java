package org.efrenjm.investingtracker.application.service;

import org.efrenjm.investingtracker.application.port.out.*;
import org.efrenjm.investingtracker.domain.exception.AuthenticationDomainException;
import org.efrenjm.investingtracker.domain.exception.DomainValidationException;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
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
	@Mock
	private VerificationCodeHasherPort verificationCodeHasherPort;

	private AuthenticationService authenticationService;

	@BeforeEach
	void setUp() {
		authenticationService = new AuthenticationService(
				userRepositoryPort,
				organizationRepositoryPort,
				passwordEncoderPort,
				tokenProviderPort,
				emailSenderPort,
				transactionalPort,
				verificationCodeHasherPort
		);
	}

	@Test
	void loginSucceedsForActiveUserWithValidPassword() {
		User user = User.builder()
				.id("u1")
				.email("test@example.com")
				.password("encoded")
				.active(true)
				.tokenVersion(2L)
				.build();

		when(userRepositoryPort.findByEmail("test@example.com")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("secret", "encoded")).thenReturn(true);
		when(userRepositoryPort.save(any(User.class))).thenReturn(Mono.just(user));
		when(tokenProviderPort.generateToken("u1", 2L)).thenReturn("jwt-token");

		StepVerifier.create(authenticationService.login("  Test@Example.COM ", "secret"))
				.expectNext("jwt-token")
				.verifyComplete();
	}

	@Test
	void loginRejectsInactiveUserWithSameAuthenticationException() {
		User user = User.builder()
				.id("u1")
				.email("test@example.com")
				.password("encoded")
				.active(false)
				.build();

		when(userRepositoryPort.findByEmail("test@example.com")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("secret", "encoded")).thenReturn(true);

		StepVerifier.create(authenticationService.login("test@example.com", "secret"))
				.expectErrorMatches(ex -> ex instanceof AuthenticationDomainException
						&& "Invalid credentials".equals(ex.getMessage()))
				.verify();
	}

	@Test
	void loginRunsDummyPasswordCheckWhenUserDoesNotExist() {
		when(userRepositoryPort.findByEmail("ghost@example.com")).thenReturn(Mono.empty());
		when(passwordEncoderPort.encode(anyString())).thenReturn("dummy-hash");
		when(passwordEncoderPort.matches("secret", "dummy-hash")).thenReturn(false);

		StepVerifier.create(authenticationService.login("ghost@example.com", "secret"))
				.expectError(AuthenticationDomainException.class)
				.verify();

		verify(passwordEncoderPort).matches("secret", "dummy-hash");
	}

	@Test
	void logoutIncrementsTokenVersion() {
		User user = User.builder().id("u1").tokenVersion(1L).build();
		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		StepVerifier.create(authenticationService.logout("u1"))
				.verifyComplete();

		assertEquals(2L, user.getTokenVersion());
	}

	@Test
	void registerSavesHashedOtpAndSendsRawCodeByEmail() {
		when(userRepositoryPort.existsByEmail("new@example.com")).thenReturn(Mono.just(false));
		when(userRepositoryPort.findAllByPendingEmail("new@example.com")).thenReturn(Flux.empty());
		when(passwordEncoderPort.encode("Pass123!")).thenReturn("hashed-pw");
		when(verificationCodeHasherPort.hash(anyString())).thenReturn("hashed-otp");
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId("u-new");
			return Mono.just(u);
		});
		when(emailSenderPort.sendVerificationEmail(eq("new@example.com"), anyString())).thenReturn(Mono.empty());

		StepVerifier.create(authenticationService.register("  NEW@Example.com ", "Pass123!"))
				.verifyComplete();

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepositoryPort).save(userCaptor.capture());
		assertEquals("hashed-otp", userCaptor.getValue().getVerificationCode());
		verify(emailSenderPort).sendVerificationEmail(eq("new@example.com"), argThat(code -> !code.equals("hashed-otp")));
	}

	@Test
	void registerDoesNotLeakExistingEmailAndNotifiesOwner() {
		when(userRepositoryPort.existsByEmail("dup@example.com")).thenReturn(Mono.just(true));
		when(emailSenderPort.sendExistingAccountNotification("dup@example.com")).thenReturn(Mono.empty());

		StepVerifier.create(authenticationService.register("dup@example.com", "Pass123!"))
				.verifyComplete();

		verify(emailSenderPort).sendExistingAccountNotification("dup@example.com");
		verify(userRepositoryPort, never()).save(any());
	}

	@Test
	void verifyRegistrationCodeCompletesNewUserRegistrationInTransaction() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("hashed-ABC123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.active(false)
				.build();

		Organization savedOrg = Organization.builder().id("org-1").name("Personal").build();

		when(userRepositoryPort.findAllByPendingEmail("alice@example.com")).thenReturn(Flux.just(user));
		when(verificationCodeHasherPort.hash("ABC123")).thenReturn("hashed-ABC123");
		when(userRepositoryPort.existsByEmail("alice@example.com")).thenReturn(Mono.just(false));
		when(organizationRepositoryPort.save(any(Organization.class))).thenReturn(Mono.just(savedOrg));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
		when(transactionalPort.executeInTransaction(any())).thenAnswer(inv -> inv.getArgument(0));

		StepVerifier.create(authenticationService.verifyRegistrationCode("alice@example.com", "ABC123"))
				.verifyComplete();

		assertTrue(user.isActive());
		assertEquals("alice@example.com", user.getEmail());
		assertTrue(user.getOrganizationIds().contains("org-1"));
	}

	@Test
	void verifyRegistrationCodeIncrementsAttemptsAndInvalidatesOnLimit() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("hashed-ABC123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.verificationAttempts(User.MAX_VERIFICATION_ATTEMPTS - 1)
				.active(false)
				.build();

		when(userRepositoryPort.findAllByPendingEmail("alice@example.com")).thenReturn(Flux.just(user));
		when(verificationCodeHasherPort.hash("WRONG1")).thenReturn("hashed-WRONG1");
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		StepVerifier.create(authenticationService.verifyRegistrationCode("alice@example.com", "WRONG1"))
				.expectError(DomainValidationException.class)
				.verify();

		assertNull(user.getVerificationCode());
		verify(userRepositoryPort).save(user);
	}

	@Test
	void verifyRegistrationCodeDoesNotAutoResendOnExpiredCode() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("hashed-ABC123")
				.codeExpiration(now.minus(1, ChronoUnit.MINUTES))
				.active(false)
				.build();

		when(userRepositoryPort.findAllByPendingEmail("alice@example.com")).thenReturn(Flux.just(user));

		StepVerifier.create(authenticationService.verifyRegistrationCode("alice@example.com", "ABC123"))
				.expectError(DomainValidationException.class)
				.verify();

		verify(emailSenderPort, never()).sendVerificationEmail(anyString(), anyString());
		verify(userRepositoryPort, never()).save(any());
	}

	@Test
	void refreshVerificationCodeSilentlyIgnoresUnknownEmailAndCooldown() {
		when(userRepositoryPort.findAllByPendingEmail("unknown@example.com")).thenReturn(Flux.empty());

		StepVerifier.create(authenticationService.refreshVerificationCode("unknown@example.com"))
				.verifyComplete();

		User recentUser = User.builder()
				.id("u1")
				.updateEmailRequest("recent@example.com")
				.lastCodeSentAt(Instant.now())
				.build();
		when(userRepositoryPort.findAllByPendingEmail("recent@example.com")).thenReturn(Flux.just(recentUser));

		StepVerifier.create(authenticationService.refreshVerificationCode("recent@example.com"))
				.verifyComplete();

		verify(userRepositoryPort, never()).save(any());
		verify(emailSenderPort, never()).sendVerificationEmail(anyString(), anyString());
	}

	@Test
	void requestEmailUpdateSilentlyCompletesWhenEmailIsAlreadyTaken() {
		User user = User.builder()
				.id("u1")
				.email("old@example.com")
				.active(true)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(userRepositoryPort.existsByEmail("taken@example.com")).thenReturn(Mono.just(true));

		StepVerifier.create(authenticationService.requestEmailUpdate("u1", "taken@example.com"))
				.verifyComplete();

		verify(userRepositoryPort, never()).save(any());
		verify(emailSenderPort, never()).sendVerificationEmail(anyString(), anyString());
	}

	@Test
	void verifyEmailUpdateCodeUpdatesEmailAndRevokesSessions() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("u1")
				.email("old@example.com")
				.updateEmailRequest("new@example.com")
				.verificationCode("hashed-OTP123")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.tokenVersion(1L)
				.active(true)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(verificationCodeHasherPort.hash("OTP123")).thenReturn("hashed-OTP123");
		when(userRepositoryPort.existsByEmail("new@example.com")).thenReturn(Mono.just(false));
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		StepVerifier.create(authenticationService.verifyEmailUpdateCode("u1", "OTP123"))
				.verifyComplete();

		assertEquals("new@example.com", user.getEmail());
		assertEquals(2L, user.getTokenVersion());
	}

	@Test
	void updatePasswordRevokesExistingSessions() {
		User user = User.builder()
				.id("u1")
				.password("old-hash")
				.tokenVersion(3L)
				.active(true)
				.build();

		when(userRepositoryPort.findById("u1")).thenReturn(Mono.just(user));
		when(passwordEncoderPort.matches("OldPass1!", "old-hash")).thenReturn(true);
		when(passwordEncoderPort.encode("NewPass1!")).thenReturn("new-hash");
		when(userRepositoryPort.save(any(User.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

		StepVerifier.create(authenticationService.updatePassword("u1", "OldPass1!", "NewPass1!"))
				.verifyComplete();

		assertEquals("new-hash", user.getPassword());
		assertEquals(4L, user.getTokenVersion());
	}
}
