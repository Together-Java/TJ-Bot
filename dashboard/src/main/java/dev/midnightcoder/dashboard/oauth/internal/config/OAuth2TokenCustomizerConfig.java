package dev.midnightcoder.dashboard.oauth.internal.config;

import dev.midnightcoder.dashboard.identity.IIdentityService;
import dev.midnightcoder.dashboard.identity.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
@Configuration
@RequiredArgsConstructor
public class OAuth2TokenCustomizerConfig {

    private final IIdentityService identityService;

    @Bean
    public OAuth2TokenCustomizer<JwtEncodingContext> tokenCustomizer() {
        return context -> {
            var principal = context.getPrincipal();
            if (principal == null) {
                return;
            }

            var username = principal.getName();
            var userOpt = identityService.findUserByEmail(username)
                .or(() -> identityService.findUserByNicknameOrNull(username));

            var roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

            if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
                context.getClaims().claims(claims -> addAccessTokenClaims(claims, roles, userOpt));
            }

            if ("id_token".equals(context.getTokenType().getValue())) {
                context.getClaims().claims(claims -> addIdTokenClaims(claims, roles, userOpt));
            }
        };
    }

    private void addAccessTokenClaims(Map<String, Object> claims, List<String> roles,
            Optional<UserResponse> userOpt) {
        claims.put("roles", roles);
        userOpt.ifPresent(user -> {
            claims.put("user_id", user.id());
            addCommonUserClaims(claims, user);
        });
    }

    private void addIdTokenClaims(Map<String, Object> claims, List<String> roles,
            Optional<UserResponse> userOpt) {
        claims.put("roles", roles);
        userOpt.ifPresent(user -> addCommonUserClaims(claims, user));
    }

    private void addCommonUserClaims(Map<String, Object> claims, UserResponse user) {
        claims.put("nickname", user.nickname());
        claims.put("email", user.email());
        if (user.avatarUrl() != null) {
            claims.put("avatar_url", user.avatarUrl());
        }
    }
}
