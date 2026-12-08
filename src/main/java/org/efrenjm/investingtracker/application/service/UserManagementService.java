package org.efrenjm.investingtracker.application.service;

import lombok.RequiredArgsConstructor;
import org.efrenjm.investingtracker.application.dto.OrganizationSummary;
import org.efrenjm.investingtracker.application.dto.PublicProfile;
import org.efrenjm.investingtracker.application.dto.UpdateProfileCommand;
import org.efrenjm.investingtracker.application.dto.UserProfileResult;
import org.efrenjm.investingtracker.application.port.in.UserManagementUseCase;
import org.efrenjm.investingtracker.application.port.out.OrganizationRepositoryPort;
import org.efrenjm.investingtracker.application.port.out.TransactionalPort;
import org.efrenjm.investingtracker.application.port.out.UserRepositoryPort;
import org.efrenjm.investingtracker.domain.exception.ResourceNotFoundException;
import org.efrenjm.investingtracker.domain.model.user.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class UserManagementService implements UserManagementUseCase {
	private static final String NOT_FOUND_SUFFIX = " not found";

	private final UserRepositoryPort userRepositoryPort;
	private final OrganizationRepositoryPort organizationRepositoryPort;
	private final TransactionalPort transactionalPort;

	@Override
	public Mono<UserProfileResult> getProfile(String userId) {
		return findUserOrError(userId).map(UserProfileResult::from);
	}

	@Override
	public Mono<UserProfileResult> updateProfile(String userId, UpdateProfileCommand command) {
		return findUserOrError(userId)
				.flatMap(user -> {
					user.setUsername(command.username());
					user.setFirstName(command.firstName());
					user.setMiddleName(command.middleName());
					user.setLastName(command.lastName());
					user.setProfilePicture(command.profilePicture());
					user.setUpdatedAt(Instant.now());
					return userRepositoryPort.save(user);
				})
				.map(UserProfileResult::from);
	}

	@Override
	public Mono<Void> deleteUser(String userId) {
		return findUserOrError(userId)
				.flatMap(user -> {
					List<String> orgIds = user.getOrganizationIds();
					Mono<Void> cleanupOrgs = (orgIds == null || orgIds.isEmpty())
							? Mono.empty()
							: organizationRepositoryPort.findAllByIds(orgIds)
									.flatMap(org -> {
										org.removeMember(userId);
										if (org.getMembers().isEmpty()) {
											return organizationRepositoryPort.deleteById(org.getId());
										}
										org.setUpdatedAt(Instant.now());
										return organizationRepositoryPort.save(org).then();
									})
									.then();

					return transactionalPort.executeInTransaction(
							cleanupOrgs.then(userRepositoryPort.deleteById(userId))
					);
				});
	}

	@Override
	public Flux<PublicProfile> getFriends(String userId) {
		return findUserOrError(userId)
				.flatMapMany(user -> {
					List<String> friendIds = user.getFriendIds();
					if (friendIds == null || friendIds.isEmpty()) {
						return Flux.empty();
					}
					return userRepositoryPort.findAllByIds(friendIds)
							.map(PublicProfile::from);
				});
	}

	@Override
	public Mono<UserProfileResult> addFriend(String userId, String friendId) {
		return findUserOrError(userId)
				.flatMap(user -> userRepositoryPort.findById(friendId)
						.switchIfEmpty(Mono.error(new ResourceNotFoundException("User with id " + friendId + NOT_FOUND_SUFFIX)))
						.flatMap(friend -> {
							user.addFriend(friend.getId());
							user.setUpdatedAt(Instant.now());
							return userRepositoryPort.save(user);
						}))
				.map(UserProfileResult::from);
	}

	@Override
	public Mono<UserProfileResult> removeFriend(String userId, String friendId) {
		return findUserOrError(userId)
				.flatMap(user -> {
					user.removeFriend(friendId);
					user.setUpdatedAt(Instant.now());
					return userRepositoryPort.save(user);
				})
				.map(UserProfileResult::from);
	}

	@Override
	public Flux<OrganizationSummary> getOrganizations(String userId) {
		return findUserOrError(userId)
				.flatMapMany(user -> {
					List<String> orgIds = user.getOrganizationIds();
					if (orgIds == null || orgIds.isEmpty()) {
						return Flux.empty();
					}
					return organizationRepositoryPort.findAllByIds(orgIds)
							.map(OrganizationSummary::from);
				});
	}

	@Override
	public Mono<UserProfileResult> joinOrganization(String userId, String organizationId) {
		return findUserOrError(userId)
				.flatMap(user -> organizationRepositoryPort.findById(organizationId)
						.switchIfEmpty(Mono.error(new ResourceNotFoundException("Organization with id " + organizationId + NOT_FOUND_SUFFIX)))
						.flatMap(org -> {
							Instant now = Instant.now();
							user.addOrganization(org.getId());
							user.setUpdatedAt(now);
							org.addMember(user.getId(), "MEMBER");
							org.setUpdatedAt(now);
							return transactionalPort.executeInTransaction(
									organizationRepositoryPort.save(org)
											.then(userRepositoryPort.save(user))
							);
						}))
				.map(UserProfileResult::from);
	}

	@Override
	public Mono<UserProfileResult> quitOrganization(String userId, String organizationId) {
		return findUserOrError(userId)
				.flatMap(user -> organizationRepositoryPort.findById(organizationId)
						.switchIfEmpty(Mono.error(new ResourceNotFoundException("Organization with id " + organizationId + NOT_FOUND_SUFFIX)))
						.flatMap(org -> {
							Instant now = Instant.now();
							user.removeOrganization(organizationId);
							user.setUpdatedAt(now);
							org.removeMember(userId);
							org.setUpdatedAt(now);
							return transactionalPort.executeInTransaction(
									organizationRepositoryPort.save(org)
											.then(userRepositoryPort.save(user))
							);
						}))
				.map(UserProfileResult::from);
	}

	private Mono<User> findUserOrError(String userId) {
		return userRepositoryPort.findById(userId)
				.switchIfEmpty(Mono.error(new ResourceNotFoundException("User with id " + userId + NOT_FOUND_SUFFIX)));
	}
}
