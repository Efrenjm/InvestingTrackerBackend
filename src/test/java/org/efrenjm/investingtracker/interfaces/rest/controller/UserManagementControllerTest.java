package org.efrenjm.investingtracker.interfaces.rest.controller;

import org.efrenjm.investingtracker.application.dto.UserProfileResult;
import org.efrenjm.investingtracker.application.port.in.UserManagementUseCase;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.efrenjm.investingtracker.infrastructure.config.WebFluxConfig;
import org.efrenjm.investingtracker.infrastructure.security.SecurityConfig;
import org.efrenjm.investingtracker.interfaces.rest.advice.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.Optional;

import static org.mockito.Mockito.when;

@WebFluxTest(controllers = UserManagementController.class)
@Import({SecurityConfig.class, WebFluxConfig.class, GlobalExceptionHandler.class})
class UserManagementControllerTest {

	@Autowired
	private WebTestClient webTestClient;

	@MockitoBean
	private UserManagementUseCase userManagementUseCase;

	@MockitoBean
	private TokenProviderPort tokenProviderPort;

	@MockitoBean
	private UserRepositoryPort userRepositoryPort;

	@Test
	void fetchProfileReturnsProfileWithoutSensitiveFields() {
		User activeUser = User.builder().id("u-1").active(true).tokenVersion(2L).build();
		when(tokenProviderPort.parseValidToken("valid-jwt"))
				.thenReturn(Optional.of(new TokenProviderPort.TokenClaims("u-1", 2L)));
		when(userRepositoryPort.findById("u-1")).thenReturn(Mono.just(activeUser));

		UserProfileResult result = new UserProfileResult(
				"u-1", "alice@example.com", "Alice", null, "Smith", null
		);
		when(userManagementUseCase.getProfile("u-1")).thenReturn(Mono.just(result));

		webTestClient.get()
				.uri("/user")
				.cookie("jwt", "valid-jwt")
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.id").isEqualTo("u-1")
				.jsonPath("$.email").isEqualTo("alice@example.com")
				.jsonPath("$.password").doesNotExist()
				.jsonPath("$.verificationCode").doesNotExist();
	}

	@Test
	void fetchProfileRejectsRevokedJwtTokenVersion() {
		User activeUser = User.builder().id("u-1").active(true).tokenVersion(3L).build();
		when(tokenProviderPort.parseValidToken("revoked-jwt"))
				.thenReturn(Optional.of(new TokenProviderPort.TokenClaims("u-1", 2L)));
		when(userRepositoryPort.findById("u-1")).thenReturn(Mono.just(activeUser));

		webTestClient.get()
				.uri("/user")
				.cookie("jwt", "revoked-jwt")
				.exchange()
				.expectStatus().isUnauthorized();
	}

	@Test
	void fetchProfileRejectsUnauthenticatedRequest() {
		webTestClient.get()
				.uri("/user")
				.exchange()
				.expectStatus().isUnauthorized();
	}
}
