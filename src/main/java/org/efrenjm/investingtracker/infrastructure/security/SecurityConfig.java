package org.efrenjm.investingtracker.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.infrastructure.config.AppProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.security.web.server.csrf.ServerCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Mono;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(AppProperties.class)
@RequiredArgsConstructor
public class SecurityConfig {
	private final TokenProviderPort tokenProviderPort;
	private final UserRepositoryPort userRepositoryPort;
	private final AppProperties appProperties;

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		CookieServerCsrfTokenRepository csrfTokenRepository = CookieServerCsrfTokenRepository.withHttpOnlyFalse();
		csrfTokenRepository.setCookieCustomizer(cookie -> cookie
				.path("/")
				.secure(appProperties.cookie().secure())
				.sameSite(appProperties.cookie().sameSite()));

		WebFilter csrfCookieWebFilter = (exchange, chain) -> {
			Mono<CsrfToken> csrfToken = exchange.getAttribute(CsrfToken.class.getName());
			if (csrfToken == null) {
				return chain.filter(exchange);
			}
			return csrfToken.then(Mono.defer(() -> chain.filter(exchange)));
		};

		return http
				.cors(cors -> cors.configurationSource(corsConfigurationSource()))
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfTokenRepository)
						.csrfTokenRequestHandler(new ServerCsrfTokenRequestAttributeHandler())
				)
				.headers(headers -> headers
						.referrerPolicy(referrer -> referrer
								.policy(ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
						.contentSecurityPolicy(csp -> csp
								.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
				)
				.formLogin(ServerHttpSecurity.FormLoginSpec::disable)
				.httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
				.authorizeExchange(exchange -> exchange
						.pathMatchers(HttpMethod.GET, "/auth/csrf").permitAll()
						.pathMatchers(
								HttpMethod.POST,
								"/auth/login",
								"/auth/register",
								"/auth/refresh-code",
								"/auth/verify-code"
						).permitAll()
						.anyExchange().authenticated()
				)
				.addFilterAfter(csrfCookieWebFilter, SecurityWebFiltersOrder.CSRF)
				.addFilterAt(new JwtAuthenticationFilter(tokenProviderPort, userRepositoryPort), SecurityWebFiltersOrder.AUTHENTICATION)
				.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		if (appProperties.baseUrl() != null && !appProperties.baseUrl().isBlank()) {
			configuration.setAllowedOrigins(List.of(appProperties.baseUrl()));
		}
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "Authorization", "Accept"));
		configuration.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
