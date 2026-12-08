package org.efrenjm.investingtracker.domain.model.user;

import org.efrenjm.investingtracker.domain.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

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
				.verificationCode("ABC123")
				.codeUsage(CodeUsage.EMAIL_VERIFICATION)
				.codeExpiration(now.plus(5, ChronoUnit.MINUTES))
				.build();

		assertTrue(user.isNewUser());
		assertTrue(user.hasMatchingCode("ABC123"));
		assertFalse(user.isVerificationExpired(now));

		user.applyVerifiedCode(now);

		assertEquals("alice@example.com", user.getEmail());
		assertNull(user.getUpdateEmailRequest());
		assertNull(user.getVerificationCode());
		assertNull(user.getCodeUsage());
		assertNull(user.getCodeExpiration());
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
