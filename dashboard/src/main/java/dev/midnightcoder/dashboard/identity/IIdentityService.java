package dev.midnightcoder.dashboard.identity;


import dev.midnightcoder.dashboard.identity.dto.*;
import dev.midnightcoder.dashboard.identity.internal.MidnightUser;

import java.util.List;
import java.util.Optional;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-09-29
 */
public interface IIdentityService {
    Optional<UserResponse> findUserByEmail(String email);

    Optional<UserResponse> findUserByNicknameOrNull(String nickname);

    Optional<UserResponse> findUserByDiscordId(String discordId);

    UserResponse register(UserRegistrationRequest request);

    UserResponse registerWithDiscord(String discordId, String username);

    UserResponse login(LoginRequest request);

    UserResponse findUser(String details);

    UserResponse findUserById(String id);

    UserResponse findUserByNickname(String nickname);

    List<UserResponse> searchUsers(String query);

    List<UserResponse> findAllUsers();

    List<MidnightUser> getByNicknameOrEmail(String nickname, String email);

    void deleteUser(String userId);

    void updateUserStatus(String userId, ActivityStatus status);

    void changePassword(String userId, PasswordChangeRequest request);

    long countUsers();

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);

}
