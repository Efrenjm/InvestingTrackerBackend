package org.efrenjm.investingtracker.interfaces.rest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.dto.OrganizationSummary;
import org.efrenjm.investingtracker.application.dto.PublicProfile;
import org.efrenjm.investingtracker.application.port.in.UserManagementUseCase;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedPrincipal;
import org.efrenjm.investingtracker.infrastructure.security.AuthenticatedUser;
import org.efrenjm.investingtracker.interfaces.rest.dto.user.IdRequestDTO;
import org.efrenjm.investingtracker.interfaces.rest.dto.user.ProfileResponseDTO;
import org.efrenjm.investingtracker.interfaces.rest.dto.user.ProfileUpdateRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/user")
public class UserManagementController {
	private final UserManagementUseCase userManagementUseCase;

	@GetMapping
	public Mono<ResponseEntity<ProfileResponseDTO>> fetchProfile(@AuthenticatedUser AuthenticatedPrincipal principal) {
		return userManagementUseCase.getProfile(principal.userId())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}

	@PutMapping
	public Mono<ResponseEntity<ProfileResponseDTO>> updateProfile(
			@RequestBody ProfileUpdateRequestDTO updateRequest,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return userManagementUseCase.updateProfile(principal.userId(), updateRequest.toCommand())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}

	@DeleteMapping
	public Mono<ResponseEntity<Void>> deleteProfile(@AuthenticatedUser AuthenticatedPrincipal principal) {
		return userManagementUseCase.deleteUser(principal.userId())
				.thenReturn(ResponseEntity.noContent().build());
	}

	@GetMapping("/friends")
	public Mono<ResponseEntity<List<PublicProfile>>> getFriends(@AuthenticatedUser AuthenticatedPrincipal principal) {
		return userManagementUseCase.getFriends(principal.userId())
				.collectList()
				.map(ResponseEntity::ok);
	}

	@PostMapping("/friends")
	public Mono<ResponseEntity<ProfileResponseDTO>> addFriend(
			@Valid @RequestBody IdRequestDTO request,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return userManagementUseCase.addFriend(principal.userId(), request.getId())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}

	@DeleteMapping("/friends")
	public Mono<ResponseEntity<ProfileResponseDTO>> deleteFriend(
			@Valid @RequestBody IdRequestDTO request,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return userManagementUseCase.removeFriend(principal.userId(), request.getId())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}

	@GetMapping("/organizations")
	public Mono<ResponseEntity<List<OrganizationSummary>>> getOrganizations(@AuthenticatedUser AuthenticatedPrincipal principal) {
		return userManagementUseCase.getOrganizations(principal.userId())
				.collectList()
				.map(ResponseEntity::ok);
	}

	@PostMapping("/organizations")
	public Mono<ResponseEntity<ProfileResponseDTO>> joinOrganization(
			@Valid @RequestBody IdRequestDTO request,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return userManagementUseCase.joinOrganization(principal.userId(), request.getId())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}

	@DeleteMapping("/organizations")
	public Mono<ResponseEntity<ProfileResponseDTO>> quitOrganization(
			@Valid @RequestBody IdRequestDTO request,
			@AuthenticatedUser AuthenticatedPrincipal principal
	) {
		return userManagementUseCase.quitOrganization(principal.userId(), request.getId())
				.map(result -> ResponseEntity.ok(ProfileResponseDTO.from(result)));
	}
}
