package org.efrenjm.investingtracker.application.port.out;

public interface VerificationCodeHasherPort {
	String hash(String rawCode);
}
