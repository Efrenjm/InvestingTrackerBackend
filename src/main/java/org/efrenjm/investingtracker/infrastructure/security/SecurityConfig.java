package org.efrenjm.investingtracker.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.port.out.TokenProviderPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {
	private final TokenProviderPort tokenProviderPort;
	private final UserRepositoryPort userRepositoryPort;

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		return http
				.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.formLogin(ServerHttpSecurity.FormLoginSpec::disable)
				.httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
				.authorizeExchange(exchange -> exchange
						.pathMatchers(
								"/auth/login",
								"/auth/register",
								"/auth/refresh-code/**",
								"/auth/verify-code"
						).permitAll()
						.anyExchange().authenticated()
				)
				.addFilterAt(new JwtAuthenticationFilter(tokenProviderPort, userRepositoryPort), SecurityWebFiltersOrder.AUTHENTICATION)
				.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
