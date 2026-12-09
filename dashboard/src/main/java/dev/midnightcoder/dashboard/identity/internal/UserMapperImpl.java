package dev.midnightcoder.dashboard.identity.internal;

import dev.midnightcoder.dashboard.identity.UserMapper;
import dev.midnightcoder.dashboard.identity.dto.UserResponse;
import org.springframework.stereotype.Component;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-24
 */
@Component
class UserMapperImpl implements UserMapper {

    @Override
    public UserResponse toResponse(MidnightUser user) {
        return new UserResponse(user.getId(), user.getNickname(), user.getEmail(), null,
                user.getCreatedAt());
    }
}
