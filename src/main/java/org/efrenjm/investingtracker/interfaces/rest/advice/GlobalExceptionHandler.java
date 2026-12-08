package org.efrenjm.investingtracker.interfaces.rest.advice;

import lombok.extern.slf4j.Slf4j;
import org.efrenjm.investingtracker.domain.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(DomainValidationException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(DomainValidationException ex) {
		return build(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(WebExchangeBindException.class)
	public ResponseEntity<ApiErrorResponse> handleBindValidation(WebExchangeBindException ex) {
		String message = ex.getBindingResult()
				.getFieldErrors()
				.stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.collect(Collectors.joining(", "));
		return build(HttpStatus.BAD_REQUEST, message);
	}

	@ExceptionHandler(AuthenticationDomainException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationDomainException ex) {
		return build(HttpStatus.UNAUTHORIZED, ex.getMessage());
	}

	@ExceptionHandler(AuthorizationDomainException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthorization(AuthorizationDomainException ex) {
		return build(HttpStatus.FORBIDDEN, ex.getMessage());
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(ResourceConflictException.class)
	public ResponseEntity<ApiErrorResponse> handleConflict(ResourceConflictException ex) {
		return build(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
	}

	private ResponseEntity<ApiErrorResponse> build(HttpStatus status, String message) {
		return ResponseEntity.status(status)
				.body(ApiErrorResponse.of(status.value(), status.getReasonPhrase(), message));
	}
}
