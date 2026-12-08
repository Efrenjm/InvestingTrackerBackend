package org.efrenjm.investingtracker.infrastructure.security;

import org.efrenjm.investingtracker.domain.exception.AuthenticationDomainException;
import org.springframework.core.MethodParameter;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

public class AuthenticatedUserResolver implements HandlerMethodArgumentResolver {
	public static final String ATTRIBUTE_NAME = "authenticatedUser";

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(AuthenticatedUser.class)
				&& (AuthenticatedPrincipal.class.isAssignableFrom(parameter.getParameterType())
				|| String.class.isAssignableFrom(parameter.getParameterType()));
	}

	@Override
	public Mono<Object> resolveArgument(
			MethodParameter parameter,
			BindingContext bindingContext,
			ServerWebExchange exchange
	) {
		AuthenticatedPrincipal principal = exchange.getAttribute(ATTRIBUTE_NAME);
		if (principal == null) {
			return Mono.error(new AuthenticationDomainException("User not authenticated"));
		}
		if (String.class.isAssignableFrom(parameter.getParameterType())) {
			return Mono.just(principal.userId());
		}
		return Mono.just(principal);
	}
}
