package org.efrenjm.investingtracker.application.service;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.application.port.out.*;
import org.efrenjm.investingtracker.domain.exception.*;
import org.efrenjm.investingtracker.domain.model.organization.Account;
import org.efrenjm.investingtracker.domain.model.organization.AccountType;
import org.efrenjm.investingtracker.domain.model.organization.Organization;
import org.efrenjm.investingtracker.domain.model.organization.UserRole;
import org.efrenjm.investingtracker.domain.model.user.CodeUsage;
import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
	public Mono<String> login(String email, String phone, String password) {
		return findByEmailOrPhone(email, phone)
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
	public Mono<User> register(String email, String phone, String password) {
		if (email == null && phone == null) {
			return Mono.error(new DomainValidationException("Email or phone number is required"));
		}

		return isEmailOrPhoneTaken(email, phone)
				.flatMap(taken -> {
					if (Boolean.TRUE.equals(taken)) {
						return Mono.error(new ResourceConflictException("User already exists"));
					}

					Instant now = Instant.now();
					CodeUsage codeUsage = email != null ? CodeUsage.EMAIL_VERIFICATION : CodeUsage.PHONE_VERIFICATION;
					User newUser = User.builder()
							.updateEmailRequest(email)
							.updatePhoneRequest(phone)
							.password(passwordEncoderPort.encode(password))
							.active(false)
							.createdAt(now)
							.updatedAt(now)
							.build();

					return createAndSendVerificationCode(newUser, codeUsage);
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
						return createAndSendVerificationCode(user, user.getCodeUsage())
								.then(Mono.error(new DomainValidationException("Verification code expired. A new code was sent.")));
					}

					if (user.isNewUser()) {
						return completeRegistration(user, now);
					}
					return completeCredentialsUpdate(user, now);
				});
	}

	@Override
	public Mono<Void> refreshVerificationCode(String userId, CodeUsage codeUsage) {
		return findUserOrError(userId)
				.flatMap(user -> {
					if (user.isActive() && user.getUpdateEmailRequest() == null && user.getUpdatePhoneRequest() == null) {
						return Mono.error(new DomainValidationException("Account already verified"));
					}
					return createAndSendVerificationCode(user, codeUsage).then();
				});
	}

	@Override
	public Mono<Void> requestEmailUpdate(String userId, String newEmail) {
		if (newEmail == null || newEmail.isBlank()) {
			return Mono.error(new DomainValidationException("New email cannot be blank"));
		}

		return findUserOrError(userId)
				.flatMap(user -> {
					if (user.getUpdateEmailRequest() != null) {
						return Mono.error(new ResourceConflictException("Email update request already in progress"));
					}
					return isEmailOrPhoneTaken(newEmail, null)
							.flatMap(taken -> {
								if (Boolean.TRUE.equals(taken)) {
									return Mono.error(new ResourceConflictException("Email is already in use"));
								}
								user.setUpdateEmailRequest(newEmail);
								return createAndSendVerificationCode(user, CodeUsage.EMAIL_VERIFICATION).then();
							});
				});
	}

	@Override
	public Mono<Void> requestPhoneUpdate(String userId, String newPhone) {
		if (newPhone == null || newPhone.isBlank()) {
			return Mono.error(new DomainValidationException("New phone cannot be blank"));
		}

		return findUserOrError(userId)
				.flatMap(user -> {
					if (user.getUpdatePhoneRequest() != null) {
						return Mono.error(new ResourceConflictException("Phone update request already in progress"));
					}
					return isEmailOrPhoneTaken(null, newPhone)
							.flatMap(taken -> {
								if (Boolean.TRUE.equals(taken)) {
									return Mono.error(new ResourceConflictException("Phone number is already in use"));
								}
								user.setUpdatePhoneRequest(newPhone);
								return createAndSendVerificationCode(user, CodeUsage.PHONE_VERIFICATION).then();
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
	}

	private Mono<User> completeCredentialsUpdate(User user, Instant now) {
		user.applyVerifiedCode(now);
		return userRepositoryPort.save(user);
	}

	private Mono<User> findByEmailOrPhone(String email, String phone) {
		if (email != null && phone != null) {
			return userRepositoryPort.findByEmailAndPhoneNumber(email, phone);
		}
		if (email != null) {
			return userRepositoryPort.findByEmail(email);
		}
		if (phone != null) {
			return userRepositoryPort.findByPhoneNumber(phone);
		}
		return Mono.error(new DomainValidationException("Email or phone number is required"));
	}

	private Mono<Boolean> isEmailOrPhoneTaken(String email, String phone) {
		return userRepositoryPort.existsByEmailOrPhoneNumber(email, phone)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						return Mono.just(true);
					}
					return userRepositoryPort.findAllByPendingEmailOrPhone(email, phone)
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

	private Mono<User> createAndSendVerificationCode(User user, CodeUsage codeUsage) {
		Instant now = Instant.now();
		String code = generateVerificationCode();
		user.assignVerificationRequest(code, codeUsage, now.plus(CODE_EXPIRATION), now);

		return userRepositoryPort.save(user)
				.flatMap(savedUser -> {
					if (codeUsage == CodeUsage.EMAIL_VERIFICATION && savedUser.getUpdateEmailRequest() != null) {
						return emailSenderPort.sendVerificationEmail(savedUser.getUpdateEmailRequest(), savedUser.getVerificationCode())
								.thenReturn(savedUser);
					}
					return Mono.just(savedUser);
				});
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
