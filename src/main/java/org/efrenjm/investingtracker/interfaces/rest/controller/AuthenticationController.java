package org.efrenjm.investingtracker.interfaces.rest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.domain.model.user.CodeUsage;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedPrincipal;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedUser;
import org.efrenjm.investingtracker.infrastructure.security.JwtAuthenticationFilter;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.*;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthenticationController {
	private static final Duration COOKIE_MAX_AGE = Duration.ofHours(8);

	private final AuthUseCase authUseCase;

	@PostMapping("/login")
	public Mono<ResponseEntity<String>> login(@RequestBody LoginRequestDTO req, ServerWebExchange exchange) {
		return authUseCase.login(req.getEmail(), req.getPhone(), req.getPassword())
				.map(token -> {
					ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.JWT_COOKIE_NAME, token)
							.httpOnly(true)
							.path("/")
							.maxAge(COOKIE_MAX_AGE)
							.build();
					exchange.getResponse().addCookie(cookie);
					return ResponseEntity.ok("Logged in successfully");
				});
	}

	@PostMapping("/logout")
	public Mono<ResponseEntity<Void>> logout(ServerWebExchange exchange) {
		ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.JWT_COOKIE_NAME, "")
				.httpOnly(true)
				.path("/")
				.maxAge(Duration.ZERO)
				.build();
		exchange.getResponse().addCookie(cookie);
		return Mono.just(ResponseEntity.noContent().build());
	}

	@PostMapping("/register")
	public Mono<ResponseEntity<RegisterResponseDTO>> register(@Valid @RequestBody RegisterRequestDTO req) {
		return authUseCase.register(req.getEmail(), req.getPhone(), req.getPassword())
				.map(user -> ResponseEntity.created(URI.create("/auth/login"))
						.body(RegisterResponseDTO.from(user)));
	}

	@GetMapping("/refresh-code/{codeUsage}")
	public Mono<ResponseEntity<String>> refreshVerificationCode(
			@PathVariable String codeUsage,
			@RequestParam String userId
	) {
		CodeUsage parsedUsage = CodeUsage.fromValue(codeUsage);
		return authUseCase.refreshVerificationCode(userId, parsedUsage)
				.thenReturn(ResponseEntity.ok("Verification code sent successfully"));
	}

	@PostMapping("/verify-code")
	public Mono<ResponseEntity<VerifyCodeResponseDTO>> verifyCode(@Valid @RequestBody VerifyCodeRequestDTO req) {
		return authUseCase.verifyCode(req.getUserId(), req.getToken())
				.map(user -> ResponseEntity.created(URI.create("/user"))
						.body(VerifyCodeResponseDTO.from(user)));
	}

	@PutMapping("/email")
	public Mono<ResponseEntity<String>> updateEmail(
			@Valid @RequestBody UpdateEmailRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return authUseCase.requestEmailUpdate(principal.userId(), req.getEmail())
				.thenReturn(ResponseEntity.ok("Verification code sent to new email"));
	}

	@PutMapping("/phone")
	public Mono<ResponseEntity<String>> updatePhone(
			@Valid @RequestBody UpdatePhoneRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return authUseCase.requestPhoneUpdate(principal.userId(), req.getPhone())
				.thenReturn(ResponseEntity.ok("Verification code sent to new phone"));
	}

	@PutMapping("/password")
	public Mono<ResponseEntity<String>> updatePassword(
			@Valid @RequestBody UpdatePasswordRequestDTO req,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return authUseCase.updatePassword(principal.userId(), req.getOldPassword(), req.getNewPassword())
				.thenReturn(ResponseEntity.ok("Password updated successfully"));
	}
}
