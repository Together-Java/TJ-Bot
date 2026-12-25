package dev.midnightcoder.dashboard.oauth.dto;

import java.util.List;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
public record UserInfoResponse(String sub, String name, String email, String nickname,
        String avatarUrl, List<String> roles) {
}
