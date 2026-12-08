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

@RequiredArgsConstructor
public class AuthenticationService implements AuthUseCase {
	private static final Duration CODE_EXPIRATION = Duration.ofMinutes(10);
	private static final String ALLOWED_CHARACTERS = "AB1CD2EF3GH4IJ5KL6MN7OP8QR9STUVWXYZ";
	private static final int CODE_LENGTH = 6;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final String INVALID_CREDENTIALS = "Invalid credentials";
	private static final String USER_NOT_FOUND_TEMPLATE = "User with id %s not found";

	private final UserRepositoryPort userRepositoryPort;
	private final OrganizationRepositoryPort organizationRepositoryPort;
	private final PasswordEncoderPort passwordEncoderPort;
	private final TokenProviderPort tokenProviderPort;
	private final EmailSenderPort emailSenderPort;
	private final TransactionalPort transactionalPort;

	@Override
	public Mono<String> login(String email, String password) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null) {
			return Mono.error(new DomainValidationException("Email is required"));
		}

		return userRepositoryPort.findByEmail(normalizedEmail)
				.switchIfEmpty(Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS)))
				.flatMap(user -> {
					if (!passwordEncoderPort.matches(password, user.getPassword())) {
						return Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS));
					}
					if (!user.isActive()) {
						return Mono.error(new AuthorizationDomainException("Account is not verified"));
					}
					user.setLastLogin(Instant.now());
					return userRepositoryPort.save(user)
							.map(saved -> tokenProviderPort.generateToken(saved.getId()));
				});
	}

	@Override
	public Mono<User> register(String email, String password) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null) {
			return Mono.error(new DomainValidationException("Email is required"));
		}

		return isEmailTaken(normalizedEmail, null)
				.flatMap(taken -> {
					if (Boolean.TRUE.equals(taken)) {
						return Mono.error(new ResourceConflictException("User already exists"));
					}

					Instant now = Instant.now();
					User newUser = User.builder()
							.updateEmailRequest(normalizedEmail)
							.password(passwordEncoderPort.encode(password))
							.active(false)
							.createdAt(now)
							.updatedAt(now)
							.build();

					return createAndSendVerificationCode(newUser);
				});
	}

	@Override
	public Mono<User> verifyCode(String userId, String code) {
		return findUserOrError(userId)
				.flatMap(user -> {
					if (!user.hasMatchingCode(code)) {
						return Mono.error(new DomainValidationException("Invalid verification code"));
					}

					Instant now = Instant.now();
					if (user.isVerificationExpired(now)) {
						return createAndSendVerificationCode(user)
								.then(Mono.error(new DomainValidationException("Verification code expired. A new code was sent.")));
					}

					if (user.isNewUser()) {
						return completeRegistration(user, now);
					}
					return completeCredentialsUpdate(user, now);
				});
	}

	@Override
	public Mono<Void> refreshVerificationCode(String userId) {
		return findUserOrError(userId)
				.flatMap(user -> {
					if (user.isActive() && user.getUpdateEmailRequest() == null) {
						return Mono.error(new DomainValidationException("Account already verified"));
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

		return findUserOrError(userId)
				.flatMap(user -> {
					if (normalizedEmail.equals(user.getEmail())) {
						return Mono.error(new DomainValidationException("New email must be different from current email"));
					}
					return isEmailTaken(normalizedEmail, userId)
							.flatMap(taken -> {
								if (Boolean.TRUE.equals(taken)) {
									return Mono.error(new ResourceConflictException("Email is already in use"));
								}
								user.setUpdateEmailRequest(normalizedEmail);
								return createAndSendVerificationCode(user).then();
							});
				});
	}

	@Override
	public Mono<Void> updatePassword(String userId, String oldPassword, String newPassword) {
		return findUserOrError(userId)
				.flatMap(user -> {
					if (!passwordEncoderPort.matches(oldPassword, user.getPassword())) {
						return Mono.error(new AuthenticationDomainException(INVALID_CREDENTIALS));
					}
					user.setPassword(passwordEncoderPort.encode(newPassword));
					user.setUpdatedAt(Instant.now());
					return userRepositoryPort.save(user).then();
				});
	}

	private Mono<User> findUserOrError(String userId) {
		return userRepositoryPort.findById(userId)
				.switchIfEmpty(Mono.error(new ResourceNotFoundException(String.format(USER_NOT_FOUND_TEMPLATE, userId))));
	}

	private Mono<User> completeRegistration(User user, Instant now) {
		if (user.isActive()) {
			user.clearVerificationRequest();
			user.setUpdatedAt(now);
			return userRepositoryPort.save(user)
					.then(Mono.error(new ResourceConflictException("Account already verified")));
		}

		return ensurePendingEmailAvailable(user)
				.then(Mono.defer(() -> {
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

					return transactionalPort.executeInTransaction(registrationTx);
				}));
	}

	private Mono<User> completeCredentialsUpdate(User user, Instant now) {
		return ensurePendingEmailAvailable(user)
				.then(Mono.defer(() -> {
					user.applyVerifiedCode(now);
					return userRepositoryPort.save(user);
				}));
	}

	private Mono<Void> ensurePendingEmailAvailable(User user) {
		String pendingEmail = normalizeEmail(user.getUpdateEmailRequest());
		if (pendingEmail == null) {
			return Mono.error(new DomainValidationException("No pending email verification found"));
		}
		return userRepositoryPort.existsByEmail(pendingEmail)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return Mono.error(new ResourceConflictException("Email is already in use"));
					}
					return Mono.empty();
				});
	}

	private Mono<Boolean> isEmailTaken(String email, String excludeUserId) {
		return userRepositoryPort.existsByEmail(email)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return Mono.just(true);
					}
					return userRepositoryPort.findAllByPendingEmail(email)
							.filter(pending -> excludeUserId == null || !excludeUserId.equals(pending.getId()))
							.flatMap(this::isPendingRequestStillValid)
							.any(Boolean::booleanValue)
							.defaultIfEmpty(false);
				});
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
		Instant now = Instant.now();
		String code = generateVerificationCode();
		user.assignVerificationRequest(code, now.plus(CODE_EXPIRATION), now);

		return userRepositoryPort.save(user)
				.flatMap(savedUser -> {
					if (savedUser.getUpdateEmailRequest() != null) {
						return emailSenderPort.sendVerificationEmail(savedUser.getUpdateEmailRequest(), savedUser.getVerificationCode())
								.thenReturn(savedUser);
					}
					return Mono.just(savedUser);
				});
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
