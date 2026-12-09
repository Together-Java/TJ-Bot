package dev.midnightcoder.dashboard.identity;

import dev.midnightcoder.dashboard.identity.dto.LoginRequest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.core.user.OAuth2User;

/**
 * @author Glabay | The Midnight Coder
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @website <a href="https://midnightcoder.dev">Midnight Coder</a>
 * @since 2026-09-30
 */
public interface ICustomUserDetailsService extends UserDetailsService {
    UserDetails loadAuthenticatedUser(LoginRequest request);

    UserDetails loadAuthenticatedUser(OAuth2User oauthUser);
}
