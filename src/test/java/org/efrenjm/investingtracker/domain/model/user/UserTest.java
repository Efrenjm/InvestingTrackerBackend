package org.efrenjm.investingtracker.domain.model.user;

import org.efrenjm.investingtracker.domain.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

	@Test
	void applyVerifiedCodeUpdatesEmailAndClearsVerificationFields() {
		Instant now = Instant.now();
		User user = User.builder()
				.id("user-1")
				.updateEmailRequest("alice@example.com")
				.verificationCode("hashed-code")
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.lastCodeSentAt(now)
				.build();

		assertTrue(user.isNewUser());
		assertTrue(user.hasMatchingCode("hashed-code"));
		assertFalse(user.hasMatchingCode("wrong-hash"));
		assertFalse(user.isVerificationExpired(now));

		user.applyVerifiedCode(now);

		assertEquals("alice@example.com", user.getEmail());
		assertNull(user.getUpdateEmailRequest());
		assertNull(user.getVerificationCode());
		assertNull(user.getCodeExpiration());
		assertNull(user.getLastCodeSentAt());
		assertEquals(0, user.getVerificationAttempts());
		assertFalse(user.isNewUser());
	}

	@Test
	void isVerificationExpiredReturnsTrueWhenExpiredOrMissing() {
		Instant now = Instant.now();
		User user = User.builder()
				.codeExpiration(now.minus(1, ChronoUnit.SECONDS))
				.build();

		assertTrue(user.isVerificationExpired(now));

		user.clearVerificationRequest();
		assertTrue(user.isVerificationExpired(now));
	}

	@Test
	void recordFailedVerificationAttemptInvalidatesCodeAtMaxAttempts() {
		Instant now = Instant.now();
		User user = User.builder().id("user-1").build();
		user.assignVerificationRequest("hashed-code", now.plus(10, ChronoUnit.MINUTES), now);

		for (int i = 1; i < User.MAX_VERIFICATION_ATTEMPTS; i++) {
			assertFalse(user.recordFailedVerificationAttempt(now));
			assertEquals(i, user.getVerificationAttempts());
			assertNotNull(user.getVerificationCode());
		}

		assertTrue(user.recordFailedVerificationAttempt(now));
		assertNull(user.getVerificationCode());
		assertNull(user.getCodeExpiration());
		assertEquals(0, user.getVerificationAttempts());
	}

	@Test
	void isCodeResendInCooldownRespectsWindow() {
		Instant sentAt = Instant.now();
		User user = User.builder().lastCodeSentAt(sentAt).build();

		assertTrue(user.isCodeResendInCooldown(sentAt.plusSeconds(30), Duration.ofSeconds(60)));
		assertFalse(user.isCodeResendInCooldown(sentAt.plusSeconds(61), Duration.ofSeconds(60)));
	}

	@Test
	void revokeSessionsIncrementsTokenVersion() {
		Instant now = Instant.now();
		User user = User.builder().id("user-1").tokenVersion(2L).build();

		user.revokeSessions(now);

		assertEquals(3L, user.getTokenVersion());
		assertEquals(now, user.getUpdatedAt());
	}

	@Test
	void addFriendPreventsDuplicatesAndSelfAddition() {
		User user = User.builder().id("user-1").build();

		assertThrows(DomainValidationException.class, () -> user.addFriend("user-1"));

		user.addFriend("user-2");
		user.addFriend("user-2");

		assertEquals(1, user.getFriendIds().size());
		assertEquals("user-2", user.getFriendIds().getFirst());

		user.removeFriend("user-2");
		assertTrue(user.getFriendIds().isEmpty());
	}
}
