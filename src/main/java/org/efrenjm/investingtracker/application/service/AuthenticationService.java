package org.efrenjm.investingtracker.application.service;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.application.port.out.*;
import org.efrenjm.investingtracker.domain.exception.*;
import org.efrenjm.investingtracker.domain.model.organization.Account;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.organization.UserRole;
import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RequiredArgsConstructor
public class AuthenticationService implements AuthUseCase {
	private static final Duration CODE_EXPIRATION = Duration.ofMinutes(10);
	private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
	private static final String ALLOWED_CHARACTERS = "AB1CD2EF3GH4IJ5KL6MN7OP8QR9STUVWXYZ";
	private static final int CODE_LENGTH = 6;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final String INVALID_CREDENTIALS = "Invalid credentials";
	private static final String INVALID_VERIFICATION_CODE = "Invalid or expired verification code";
	private static final String USER_NOT_FOUND_TEMPLATE = "User with id %s not found";

	private final UserRepositoryPort userRepositoryPort;
	private final OrganizationRepositoryPort organizationRepositoryPort;
	private final PasswordEncoderPort passwordEncoderPort;
	private final TokenProviderPort tokenProviderPort;
	private final EmailSenderPort emailSenderPort;
	private final TransactionalPort transactionalPort;
	private final VerificationCodeHasherPort verificationCodeHasherPort;

	private volatile String dummyPasswordHash;

	@Override
	public Mono<String> login(String email, String password) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null) {
			return Mono.error(new DomainValidationException("Email is required"));
		}

		return userRepositoryPort.findByEmail(normalizedEmail)
				.switchIfEmpty(Mono.defer(() -> {
					verifyDummyPassword(password);
					return Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS));
				}))
				.flatMap(user -> {
					if (!passwordEncoderPort.matches(password, user.getPassword()) || !user.isActive()) {
						return Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS));
					}
					user.setLastLogin(Instant.now());
					return userRepositoryPort.save(user)
							.map(saved -> tokenProviderPort.generateToken(saved.getId(), saved.getTokenVersion()));
				});
	}

	@Override
	public Mono<Void> logout(String userId) {
		return userRepositoryPort.findById(userId)
				.flatMap(user -> {
					user.revokeSessions(Instant.now());
					return userRepositoryPort.save(user).then();
				});
	}

	@Override
	public Mono<Void> register(String email, String password) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null) {
			return Mono.error(new DomainValidationException("Email is required"));
		}

		return userRepositoryPort.existsByEmail(normalizedEmail)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return emailSenderPort.sendExistingAccountNotification(normalizedEmail)
								.onErrorResume(_ -> Mono.empty());
					}
					return hasValidPendingEmail(normalizedEmail, null)
							.flatMap(pendingExists -> {
								if (Boolean.TRUE.equals(pendingExists)) {
									return Mono.empty();
								}
								Instant now = Instant.now();
								User newUser = User.builder()
										.updateEmailRequest(normalizedEmail)
										.password(passwordEncoderPort.encode(password))
										.active(false)
										.createdAt(now)
										.updatedAt(now)
										.build();

								return createAndSendVerificationCode(newUser)
										.onErrorResume(ResourceConflictException.class, _ -> Mono.empty())
										.then();
							});
				});
	}

	@Override
	public Mono<Void> verifyRegistrationCode(String email, String code) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null || code == null || code.isBlank()) {
			return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
		}

		return userRepositoryPort.findAllByPendingEmail(normalizedEmail)
				.filter(User::isNewUser)
				.next()
				.switchIfEmpty(Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE)))
				.flatMap(user -> validateCodeAndRun(user, code, now -> completeRegistration(user, now)));
	}

	@Override
	public Mono<Void> refreshVerificationCode(String email) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null) {
			return Mono.empty();
		}

		Instant now = Instant.now();
		return userRepositoryPort.findAllByPendingEmail(normalizedEmail)
				.filter(User::hasPendingVerification)
				.next()
				.flatMap(user -> {
					if (user.isCodeResendInCooldown(now, RESEND_COOLDOWN)) {
						return Mono.empty();
					}
					return createAndSendVerificationCode(user).then();
				});
	}

	@Override
	public Mono<Void> requestEmailUpdate(String userId, String newEmail) {
		String normalizedEmail = normalizeEmail(newEmail);
		if (normalizedEmail == null) {
			return Mono.error(new DomainValidationException("New email cannot be blank"));
		}

		Instant now = Instant.now();
		return findUserOrError(userId)
				.flatMap(user -> {
					if (normalizedEmail.equals(user.getEmail())) {
						return Mono.error(new DomainValidationException("New email must be different from current email"));
					}
					if (user.isCodeResendInCooldown(now, RESEND_COOLDOWN)) {
						return Mono.error(new DomainValidationException("Please wait before requesting another verification code"));
					}
					return isEmailTaken(normalizedEmail, userId)
							.flatMap(taken -> {
								if (Boolean.TRUE.equals(taken)) {
									return Mono.empty();
								}
								user.setUpdateEmailRequest(normalizedEmail);
								return createAndSendVerificationCode(user).then();
							});
				});
	}

	@Override
	public Mono<Void> verifyEmailUpdateCode(String userId, String code) {
		if (code == null || code.isBlank()) {
			return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
		}

		return findUserOrError(userId)
				.flatMap(user -> {
					if (!user.hasPendingVerification() || user.isNewUser()) {
						return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
					}
					return validateCodeAndRun(user, code, now -> completeEmailUpdate(user, now));
				});
	}

	@Override
	public Mono<Void> updatePassword(String userId, String oldPassword, String newPassword) {
		return findUserOrError(userId)
				.flatMap(user -> {
					if (!passwordEncoderPort.matches(oldPassword, user.getPassword())) {
						return Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS));
					}
					Instant now = Instant.now();
					user.setPassword(passwordEncoderPort.encode(newPassword));
					user.revokeSessions(now);
					return userRepositoryPort.save(user).then();
				});
	}

	private Mono<Void> validateCodeAndRun(User user, String rawCode, java.util.function.Function<Instant, Mono<Void>> onVerified) {
		Instant now = Instant.now();
		if (user.getVerificationCode() == null || user.isVerificationExpired(now)) {
			return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
		}

		String hashedCode = verificationCodeHasherPort.hash(rawCode);
		if (!user.hasMatchingCode(hashedCode)) {
			user.recordFailedVerificationAttempt(now);
			return userRepositoryPort.save(user)
					.then(Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE)));
		}

		return onVerified.apply(now);
	}

	private Mono<User> findUserOrError(String userId) {
		return userRepositoryPort.findById(userId)
				.switchIfEmpty(Mono.error(new ResourceNotFoundException(String.format(USER_NOT_FOUND_TEMPLATE, userId))));
	}

	private Mono<Void> completeRegistration(User user, Instant now) {
		if (user.isActive()) {
			user.clearVerificationRequest();
			user.setUpdatedAt(now);
			return userRepositoryPort.save(user)
					.then(Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE)));
		}

		String pendingEmail = normalizeEmail(user.getUpdateEmailRequest());
		if (pendingEmail == null) {
			return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
		}

		return userRepositoryPort.existsByEmail(pendingEmail)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return userRepositoryPort.deleteById(user.getId())
								.then(Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE)));
					}

					Account personalAccount = Account.builder()
							.name("Personal")
							.description("Personal account")
							.type(AccountType.DEBIT)
							.available(0.0)
							.createdAt(now)
							.updatedAt(now)
							.build();

					Organization personalOrg = Organization.builder()
							.name("Personal")
							.description("Personal organization")
							.accounts(new ArrayList<>(List.of(personalAccount)))
							.members(new ArrayList<>(List.of(new UserRole(user.getId(), "OWNER"))))
							.createdBy(user.getId())
							.createdAt(now)
							.updatedAt(now)
							.build();

					Mono<User> registrationTx = organizationRepositoryPort.save(personalOrg)
							.flatMap(savedOrg -> {
								user.addOrganization(savedOrg.getId());
								user.setActive(true);
								user.applyVerifiedCode(now);
								return userRepositoryPort.save(user);
							});

					return transactionalPort.executeInTransaction(registrationTx)
							.onErrorMap(ResourceConflictException.class, _ -> new DomainValidationException(INVALID_VERIFICATION_CODE))
							.then();
				});
	}

	private Mono<Void> completeEmailUpdate(User user, Instant now) {
		String pendingEmail = normalizeEmail(user.getUpdateEmailRequest());
		if (pendingEmail == null) {
			return Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE));
		}

		return userRepositoryPort.existsByEmail(pendingEmail)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						user.clearPendingCredentialUpdates();
						user.setUpdatedAt(now);
						return userRepositoryPort.save(user)
								.then(Mono.error(new DomainValidationException(INVALID_VERIFICATION_CODE)));
					}
					user.applyVerifiedCode(now);
					user.revokeSessions(now);
					return userRepositoryPort.save(user)
							.onErrorMap(ResourceConflictException.class, _ -> new DomainValidationException(INVALID_VERIFICATION_CODE))
							.then();
				});
	}

	private Mono<Boolean> isEmailTaken(String email, String excludeUserId) {
		return userRepositoryPort.existsByEmail(email)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return Mono.just(true);
					}
					return hasValidPendingEmail(email, excludeUserId);
				});
	}

	private Mono<Boolean> hasValidPendingEmail(String email, String excludeUserId) {
		return userRepositoryPort.findAllByPendingEmail(email)
				.filter(pending -> excludeUserId == null || !excludeUserId.equals(pending.getId()))
				.flatMap(this::isPendingRequestStillValid)
				.any(Boolean::booleanValue)
				.defaultIfEmpty(false);
	}

	private Mono<Boolean> isPendingRequestStillValid(User user) {
		Instant now = Instant.now();
		if (user.isVerificationExpired(now)) {
			if (user.isNewUser()) {
				return userRepositoryPort.deleteById(user.getId()).thenReturn(false);
			}
			user.clearPendingCredentialUpdates();
			user.setUpdatedAt(now);
			return userRepositoryPort.save(user).thenReturn(false);
		}
		return Mono.just(true);
	}

	private Mono<User> createAndSendVerificationCode(User user) {
		if (!user.hasPendingVerification()) {
			return Mono.just(user);
		}
		Instant now = Instant.now();
		String rawCode = generateVerificationCode();
		String hashedCode = verificationCodeHasherPort.hash(rawCode);
		user.assignVerificationRequest(hashedCode, now.plus(CODE_EXPIRATION), now);

		return userRepositoryPort.save(user)
				.flatMap(savedUser -> emailSenderPort.sendVerificationEmail(savedUser.getUpdateEmailRequest(), rawCode)
						.thenReturn(savedUser));
	}

	private void verifyDummyPassword(String rawPassword) {
		if (dummyPasswordHash == null) {
			dummyPasswordHash = passwordEncoderPort.encode(UUID.randomUUID().toString());
		}
		if (dummyPasswordHash != null) {
			passwordEncoderPort.matches(rawPassword, dummyPasswordHash);
		}
	}

	private String normalizeEmail(String email) {
		if (email == null || email.isBlank()) {
			return null;
		}
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String generateVerificationCode() {
		StringBuilder code = new StringBuilder(CODE_LENGTH);
		for (int i = 0; i < CODE_LENGTH; i++) {
			int idx = SECURE_RANDOM.nextInt(ALLOWED_CHARACTERS.length());
			code.append(ALLOWED_CHARACTERS.charAt(idx));
		}
		return code.toString();
	}
}
