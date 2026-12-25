package dev.midnightcoder.dashboard.oauth.dto;

import java.util.Set;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
public record OAuthClientResponse(String id, String clientId, String clientSecret,
        String clientName, Set<String> redirectUris, Set<String> scopes) {
}
