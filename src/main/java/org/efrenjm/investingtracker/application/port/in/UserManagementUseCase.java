package org.efrenjm.investingtracker.application.port.in;

import org.efrenjm.investingtracker.application.dto.OrganizationSummary;
import org.efrenjm.investingtracker.application.dto.PublicProfile;
import org.efrenjm.investingtracker.application.dto.UpdateProfileCommand;
import org.efrenjm.investingtracker.application.dto.UserProfileResult;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserManagementUseCase {
	Mono<UserProfileResult> getProfile(String userId);

	Mono<UserProfileResult> updateProfile(String userId, UpdateProfileCommand command);

	Mono<Void> deleteUser(String userId);

	Flux<PublicProfile> getFriends(String userId);

	Mono<UserProfileResult> addFriend(String userId, String friendId);

	Mono<UserProfileResult> removeFriend(String userId, String friendId);

	Flux<OrganizationSummary> getOrganizations(String userId);

	Mono<UserProfileResult> joinOrganization(String userId, String organizationId);

	Mono<UserProfileResult> quitOrganization(String userId, String organizationId);
}
