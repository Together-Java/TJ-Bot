package dev.midnightcoder.dashboard.identity;


import dev.midnightcoder.dashboard.identity.dto.UserResponse;
import dev.midnightcoder.dashboard.identity.internal.MidnightUser;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-24
 */
public interface UserMapper {
    UserResponse toResponse(MidnightUser user);
}
