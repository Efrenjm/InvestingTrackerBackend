package org.efrenjm.investingtracker.interfaces.rest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedPrincipal;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedUser;
import org.efrenjm.investingtracker.infrastructure.security.JwtAuthenticationFilter;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.*;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthenticationController {
	private static final String GENERIC_VERIFICATION_SENT_MESSAGE =
			"If the email is eligible, a verification code has been sent";

	private final AuthUseCase authUseCase;
	private final AppProperties appProperties;

	@GetMapping("/csrf")
	public Mono<ResponseEntity<Void>> csrf() {
		return Mono.just(ResponseEntity.noContent().build());
	}

	@PostMapping("/login")
	public Mono<ResponseEntity<String>> login(@Valid @RequestBody LoginRequestDTO req, ServerWebExchange exchange) {
		return authUseCase.login(req.getEmail(), req.getPassword())
				.map(token -> {
					exchange.getResponse().addCookie(buildJwtCookie(
							token,
							Duration.ofMillis(appProperties.jwt().expirationMs())
					));
					return ResponseEntity.ok("Logged in successfully");
				});
	}

	@PostMapping("/logout")
	public Mono<ResponseEntity<Void>> logout(
			@AuthenticatedUser AuthenticatedPrincipal principal,
			ServerWebExchange exchange
	) {
		return authUseCase.logout(principal.userId())
				.then(Mono.fromSupplier(() -> {
					exchange.getResponse().addCookie(buildJwtCookie("", Duration.ZERO));
					return ResponseEntity.noContent().build();
				}));
	}

	@PostMapping("/register")
	public Mono<ResponseEntity<String>> register(@Valid @RequestBody RegisterRequestDTO req) {
		return authUseCase.register(req.getEmail(), req.getPassword())
				.thenReturn(ResponseEntity.accepted().body(GENERIC_VERIFICATION_SENT_MESSAGE));
	}

	@PostMapping("/refresh-code")
	public Mono<ResponseEntity<String>> refreshVerificationCode(@Valid @RequestBody RefreshCodeRequestDTO req) {
		return authUseCase.refreshVerificationCode(req.getEmail())
				.thenReturn(ResponseEntity.accepted().body(GENERIC_VERIFICATION_SENT_MESSAGE));
	}

	@PostMapping("/verify-code")
	public Mono<ResponseEntity<String>> verifyCode(@Valid @RequestBody VerifyCodeRequestDTO req) {
		return authUseCase.verifyRegistrationCode(req.getEmail(), req.getToken())
				.thenReturn(ResponseEntity.ok("Email verified successfully"));
	}

	@PutMapping("/email")
	public Mono<ResponseEntity<String>> updateEmail(
			@Valid @RequestBody UpdateEmailRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return authUseCase.requestEmailUpdate(principal.userId(), req.getEmail())
				.thenReturn(ResponseEntity.accepted().body(GENERIC_VERIFICATION_SENT_MESSAGE));
	}

	@PostMapping("/email/verify")
	public Mono<ResponseEntity<String>> verifyEmailUpdate(
			@Valid @RequestBody VerifyEmailUpdateRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal,
			ServerWebExchange exchange
	) {
		return authUseCase.verifyEmailUpdateCode(principal.userId(), req.getToken())
				.then(Mono.fromSupplier(() -> {
					exchange.getResponse().addCookie(buildJwtCookie("", Duration.ZERO));
					return ResponseEntity.ok("Email updated successfully");
				}));
	}

	@PutMapping("/password")
	public Mono<ResponseEntity<String>> updatePassword(
			@Valid @RequestBody UpdatePasswordRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal,
			ServerWebExchange exchange
	) {
		return authUseCase.updatePassword(principal.userId(), req.getOldPassword(), req.getNewPassword())
				.then(Mono.fromSupplier(() -> {
					exchange.getResponse().addCookie(buildJwtCookie("", Duration.ZERO));
					return ResponseEntity.ok("Password updated successfully");
				}));
	}

	private ResponseCookie buildJwtCookie(String value, Duration maxAge) {
		return ResponseCookie.from(JwtAuthenticationFilter.JWT_COOKIE_NAME, value)
				.httpOnly(true)
				.secure(appProperties.cookie().secure())
				.sameSite(appProperties.cookie().sameSite())
				.path("/")
				.maxAge(maxAge)
				.build();
	}
}
