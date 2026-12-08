package org.efrenjm.investingtracker.interfaces.rest.controller;

import org.efrenjm.investingtracker.application.port.in.AuthUseCase;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.exception.AuthenticationDomainException;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.config.WebFluxConfig;
import org.efrenjm.investingtracker.infrastructure.security.SecurityConfig;
import org.efrenjm.investingtracker.interfaces.rest.advice.GlobalExceptionHandler;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.LoginRequestDTO;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.RegisterRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@WebFluxTest(controllers = AuthenticationController.class)
@Import({SecurityConfig.class, WebFluxConfig.class, GlobalExceptionHandler.class})
class AuthenticationControllerTest {

	@Autowired
	private WebTestClient webTestClient;

	@MockitoBean
	private AuthUseCase authUseCase;

	@MockitoBean
	private TokenProviderPort tokenProviderPort;

	@MockitoBean
	private UserRepositoryPort userRepositoryPort;

	@Test
	void loginSetsHttpOnlyJwtCookieAndReturnsOk() {
		when(authUseCase.login("alice@example.com", "Secret123!"))
				.thenReturn(Mono.just("mock-jwt-token"));

		webTestClient.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new LoginRequestDTO("alice@example.com", "Secret123!"))
				.exchange()
				.expectStatus().isOk()
				.expectCookie().valueEquals("jwt", "mock-jwt-token")
				.expectCookie().httpOnly("jwt", true)
				.expectBody(String.class).isEqualTo("Logged in successfully");
	}

	@Test
	void loginReturns401ApiErrorOnInvalidCredentials() {
		when(authUseCase.login("alice@example.com", "wrong"))
				.thenReturn(Mono.error(new AuthenticationDomainException("Invalid credentials")));

		webTestClient.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new LoginRequestDTO("alice@example.com", "wrong"))
				.exchange()
				.expectStatus().isUnauthorized()
				.expectBody()
				.jsonPath("$.status").isEqualTo(401)
				.jsonPath("$.message").isEqualTo("Invalid credentials");
	}

	@Test
	void registerReturns201WithSafePayload() {
		User registered = User.builder()
				.id("u-123")
				.updateEmailRequest("new@example.com")
				.password("secret-hash")
				.verificationCode("XYZ789")
				.build();

		when(authUseCase.register("new@example.com", "ValidPass1@"))
				.thenReturn(Mono.just(registered));

		webTestClient.post()
				.uri("/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new RegisterRequestDTO("new@example.com", "ValidPass1@"))
				.exchange()
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.userId").isEqualTo("u-123")
				.jsonPath("$.email").isEqualTo("new@example.com")
				.jsonPath("$.password").doesNotExist()
				.jsonPath("$.verificationCode").doesNotExist();
	}

	@Test
	void loginTrimsEmailBeforeValidation() {
		when(authUseCase.login("alice@example.com", "Secret123!"))
				.thenReturn(Mono.just("mock-jwt-token"));

		webTestClient.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue("""
						{"email": "  alice@example.com  ", "password": "Secret123!"}
						""")
				.exchange()
				.expectStatus().isOk()
				.expectCookie().valueEquals("jwt", "mock-jwt-token");
	}

	@Test
	void registerTrimsEmailBeforeValidation() {
		User registered = User.builder()
				.id("u-123")
				.updateEmailRequest("new@example.com")
				.build();

		when(authUseCase.register("new@example.com", "ValidPass1@"))
				.thenReturn(Mono.just(registered));

		webTestClient.post()
				.uri("/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue("""
						{"email": "  new@example.com  ", "password": "ValidPass1@"}
						""")
				.exchange()
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.email").isEqualTo("new@example.com");
	}
}
