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
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.RefreshCodeRequestDTO;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.RegisterRequestDTO;
import org.efrenjm.investingtracker.interfaces.rest.dto.auth.VerifyCodeRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;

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
	void csrfEndpointIssuesReadableXsrfCookie() {
		webTestClient.get()
				.uri("/auth/csrf")
				.exchange()
				.expectStatus().isNoContent()
				.expectCookie().exists("XSRF-TOKEN")
				.expectCookie().httpOnly("XSRF-TOKEN", false)
				.expectCookie().sameSite("XSRF-TOKEN", "Lax");
	}

	@Test
	void postWithoutCsrfTokenIsRejectedWith403() {
		webTestClient.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new LoginRequestDTO("alice@example.com", "Secret123!"))
				.exchange()
				.expectStatus().isForbidden();
	}

	@Test
	void loginSetsHardenedJwtCookieAndReturnsOk() {
		when(authUseCase.login("alice@example.com", "Secret123!"))
				.thenReturn(Mono.just("mock-jwt-token"));

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new LoginRequestDTO("alice@example.com", "Secret123!"))
				.exchange()
				.expectStatus().isOk()
				.expectCookie().valueEquals("jwt", "mock-jwt-token")
				.expectCookie().httpOnly("jwt", true)
				.expectCookie().secure("jwt", false)
				.expectCookie().sameSite("jwt", "Lax")
				.expectCookie().maxAge("jwt", Duration.ofMillis(864000000L))
				.expectBody(String.class).isEqualTo("Logged in successfully");
	}

	@Test
	void loginReturns401ApiErrorOnInvalidCredentials() {
		when(authUseCase.login("alice@example.com", "wrong"))
				.thenReturn(Mono.error(new AuthenticationDomainException("Invalid credentials")));

		webTestClient.mutateWith(csrf())
				.post()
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
	void registerReturns202WithAntiEnumerationMessage() {
		when(authUseCase.register("new@example.com", "ValidPass1*"))
				.thenReturn(Mono.empty());

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new RegisterRequestDTO("new@example.com", "ValidPass1*"))
				.exchange()
				.expectStatus().isAccepted()
				.expectBody(String.class).isEqualTo("If the email is eligible, a verification code has been sent");
	}

	@Test
	void refreshCodeUsesPostAndReturns202WithGenericMessage() {
		when(authUseCase.refreshVerificationCode("new@example.com"))
				.thenReturn(Mono.empty());

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/refresh-code")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new RefreshCodeRequestDTO("new@example.com"))
				.exchange()
				.expectStatus().isAccepted()
				.expectBody(String.class).isEqualTo("If the email is eligible, a verification code has been sent");
	}

	@Test
	void verifyCodeUsesEmailAndTokenAndReturnsOk() {
		when(authUseCase.verifyRegistrationCode("new@example.com", "ABC123"))
				.thenReturn(Mono.empty());

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/verify-code")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new VerifyCodeRequestDTO("new@example.com", "ABC123"))
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class).isEqualTo("Email verified successfully");
	}

	@Test
	void logoutRevokesSessionAndClearsJwtCookie() {
		User activeUser = User.builder().id("u-1").active(true).tokenVersion(0L).build();
		when(tokenProviderPort.parseValidToken("valid-jwt"))
				.thenReturn(Optional.of(new TokenProviderPort.TokenClaims("u-1", 0L)));
		when(userRepositoryPort.findById("u-1")).thenReturn(Mono.just(activeUser));
		when(authUseCase.logout("u-1")).thenReturn(Mono.empty());

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/logout")
				.cookie("jwt", "valid-jwt")
				.exchange()
				.expectStatus().isNoContent()
				.expectCookie().maxAge("jwt", Duration.ZERO);

		verify(authUseCase).logout("u-1");
	}

	@Test
	void loginTrimsEmailBeforeValidation() {
		when(authUseCase.login("alice@example.com", "Secret123!"))
				.thenReturn(Mono.just("mock-jwt-token"));

		webTestClient.mutateWith(csrf())
				.post()
				.uri("/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue("""
						{"email": "  alice@example.com  ", "password": "Secret123!"}
						""")
				.exchange()
				.expectStatus().isOk()
				.expectCookie().valueEquals("jwt", "mock-jwt-token");
	}
}
