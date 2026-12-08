package org.efrenjm.investingtracker.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.model.user.User;
import org.springframework.http.HttpCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class JwtAuthenticationFilter implements WebFilter {
	public static final String JWT_COOKIE_NAME = "jwt";

	private final TokenProviderPort tokenProviderPort;
	private final UserRepositoryPort userRepositoryPort;

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
		String token = extractTokenFromCookie(exchange);
		Optional<TokenProviderPort.TokenClaims> parsed = tokenProviderPort.parseValidToken(token);
		if (parsed.isEmpty()) {
			return chain.filter(exchange);
		}

		TokenProviderPort.TokenClaims claims = parsed.get();
		if (!StringUtils.hasText(claims.userId())) {
			return chain.filter(exchange);
		}

		return userRepositoryPort.findById(claims.userId())
				.filter(user -> user.isActive() && user.getTokenVersion() == claims.tokenVersion())
				.onErrorResume(_ -> Mono.empty())
				.map(Optional::of)
				.defaultIfEmpty(Optional.empty())
				.flatMap(optionalUser -> {
					if (optionalUser.isEmpty()) {
						return chain.filter(exchange);
					}
					User user = optionalUser.get();
					AuthenticatedPrincipal principal = new AuthenticatedPrincipal(user.getId());
					exchange.getAttributes().put(AuthenticatedUserResolver.ATTRIBUTE_NAME, principal);

					List<SimpleGrantedAuthority> authorities = user.getRoles() == null
							? List.of()
							: user.getRoles().stream().map(SimpleGrantedAuthority::new).toList();

					UsernamePasswordAuthenticationToken authentication =
							new UsernamePasswordAuthenticationToken(principal, null, authorities);

					return chain.filter(exchange)
							.contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
				});
	}

	private String extractTokenFromCookie(ServerWebExchange exchange) {
		HttpCookie cookie = exchange.getRequest().getCookies().getFirst(JWT_COOKIE_NAME);
		return cookie != null ? cookie.getValue() : null;
	}
}
