package org.efrenjm.investingtracker.infrastructure.security;

import org.efrenjm.investingtracker.application.port.out.VerificationCodeHasherPort;
import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class HmacVerificationCodeHasherAdapter implements VerificationCodeHasherPort {
	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final String DOMAIN_SEPARATOR = "investing-tracker:otp-hmac-v1:";

	private final SecretKeySpec secretKeySpec;

	public HmacVerificationCodeHasherAdapter(AppProperties appProperties) {
		this.secretKeySpec = new SecretKeySpec(deriveKey(appProperties.jwt().secret()), HMAC_ALGORITHM);
	}

	@Override
	public String hash(String rawCode) {
		if (rawCode == null) {
			throw new IllegalArgumentException("Verification code cannot be null");
		}
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(secretKeySpec);
			byte[] digest = mac.doFinal(rawCode.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Failed to hash verification code", ex);
		}
	}

	private byte[] deriveKey(String secret) {
		try {
			MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
			return sha256.digest((DOMAIN_SEPARATOR + secret).getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Failed to derive OTP HMAC key", ex);
		}
	}
}
