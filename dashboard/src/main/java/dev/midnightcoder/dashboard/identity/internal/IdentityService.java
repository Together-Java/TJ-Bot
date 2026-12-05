package dev.midnightcoder.dashboard.identity.internal;

import dev.midnightcoder.dashboard.common.error.services.ResourceNotFoundException;
import dev.midnightcoder.dashboard.common.error.services.UserLoginException;
import dev.midnightcoder.dashboard.identity.IIdentityService;
import dev.midnightcoder.dashboard.identity.UserMapper;
import dev.midnightcoder.dashboard.identity.dto.*;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-24
 */
@Service
@NullMarked
@RequiredArgsConstructor
class IdentityService implements IIdentityService {
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final UserRoleRepository roleRepository;
    private final UserMapper userMapper;

    @Override
    public UserResponse login(LoginRequest request) {
        var user = findUserEntity(request.username());
        if (user == null)
            throw new UserLoginException("User not found");

        if (!matchesPassword(user, request.password()))
            throw new UserLoginException("Invalid password");

        return userMapper.toResponse(user);
    }

    @Override
    public List<UserResponse> searchUsers(String query) {
        return getByNicknameOrEmail(query, query).stream()
            .map(user -> new UserResponse(user.getId(), user.getNickname(), user.getEmail(),
                    user.getEmail(), user.getCreatedAt()))
            .toList();
    }

    @Override
    public Optional<UserResponse> findUserByEmail(String email) {
        return userRepository.findByEmail(email).map(userMapper::toResponse);
    }

    @Override
    public Optional<UserResponse> findUserByDiscordId(String discordId) {
        return userRepository.findByDiscordId(discordId).map(userMapper::toResponse);
    }

    @Override
    @Transactional
    public UserResponse registerWithDiscord(String discordId, String username) {
        var existing = userRepository.findByDiscordId(discordId);
        if (existing.isPresent())
            return userMapper.toResponse(existing.get());

        var cached = createNewDiscordUser(discordId, username);
        assignDefaultRolesToUser(cached);

        return userMapper.toResponse(cached);
    }

    @Override
    public UserResponse findUser(String details) {
        var user = findUserEntity(details);
        if (user == null) {
            throw new ResourceNotFoundException("User", details);
        }
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse findUserById(String id) {
        var user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse findUserByNickname(String nickname) {
        var user = userRepository.findByNicknameIgnoreCase(nickname)
            .orElseThrow(() -> new ResourceNotFoundException("User", nickname));
        return userMapper.toResponse(user);
    }

    @Override
    public Optional<UserResponse> findUserByNicknameOrNull(String nickname) {
        return userRepository.findByNicknameIgnoreCase(nickname).map(userMapper::toResponse);
    }

    @Override
    public List<MidnightUser> getByNicknameOrEmail(String nickname, String email) {
        return userRepository
            .findByNicknameContainingIgnoreCaseOrEmailContainingIgnoreCase(nickname, email);
    }

    @Nullable
    private MidnightUser findUserEntity(String details) {
        if (details.contains("@")) {
            return userRepository.findByEmail(details).orElse(null);
        }
        return userRepository.findByNicknameIgnoreCase(details).orElse(null);
    }

    private void assignDefaultRolesToUser(MidnightUser user) {
        var userRole = new UserRole();
        userRole.setEmail(user.getEmail());
        userRole.setRole("ROLE_USER");
        roleRepository.save(userRole);
    }

    private MidnightUser createNewDiscordUser(String discordId, String username) {
        var nickname = resolveUniqueNickname(username);
        var user = new MidnightUser();
        user.setDiscordId(discordId);
        user.setNickname(nickname);
        user.setEmail("discord_" + discordId + "@midnightcoder.dev");
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        return userRepository.save(user);
    }

    private String resolveUniqueNickname(String username) {
        if (!Boolean.TRUE.equals(userRepository.existsByNicknameIgnoreCase(username)))
            return username;
        return username + "_" + UUID.randomUUID().toString().substring(0, 6);
    }

    private boolean matchesPassword(MidnightUser user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPasswordHash());
    }
}
