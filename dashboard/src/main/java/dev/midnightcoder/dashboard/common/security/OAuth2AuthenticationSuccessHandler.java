package dev.midnightcoder.dashboard.common.security;

import dev.midnightcoder.dashboard.common.security.jwt.JwtService;
import dev.midnightcoder.dashboard.common.security.jwt.refresh.RefreshTokenService;
import dev.midnightcoder.dashboard.identity.ICustomUserDetailsService;
import dev.midnightcoder.dashboard.identity.IIdentityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-01-17
 */
@Component
@NullMarked
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    private final IIdentityService identityService;
    private final String redirectUrl;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final ICustomUserDetailsService userDetailsService;
    private final CookieHelper cookieHelper;

    @Value("${jwt.access-ttl-minutes}")
    private int accessTtlMinutes;
    @Value("${jwt.refresh-ttl-days}")
    private int refreshTtlDays;

    public OAuth2AuthenticationSuccessHandler(IIdentityService identityService,
            @Value("${app.oauth2.redirect-uri}") String redirectUrl, JwtService jwtService,
            RefreshTokenService refreshTokenService, ICustomUserDetailsService userDetailsService,
            CookieHelper cookieHelper) {
        this.identityService = identityService;
        this.redirectUrl = redirectUrl;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.userDetailsService = userDetailsService;
        this.cookieHelper = cookieHelper;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        var oauthUser = (OAuth2User) authentication.getPrincipal();

        var attributes = oauthUser.getAttributes();
        var discordId = (String) attributes.get("id");
        var username = (String) attributes.get("username");
        if (username == null) {
            username = "discord_user_" + UUID.randomUUID();
        }
        // Check if user exists, otherwise register from Discord profile
        final String _username = username;
        var user = identityService.findUserByDiscordId(discordId)
            .orElseGet(() -> identityService.registerWithDiscord(discordId, _username));

        var userDetails = userDetailsService.loadAuthenticatedUser(oauthUser);
        var roles =
                userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        var jwt = jwtService.generateAccessToken(user.email(), roles);
        var refreshToken = refreshTokenService.issue(user.email(), request.getHeader("User-Agent"),
                request.getRemoteHost());

        cookieHelper.setAccessCookie(response, jwt, Duration.ofMinutes(accessTtlMinutes));
        cookieHelper.setRefreshCookie(response, refreshToken.rawToken(),
                Duration.ofDays(refreshTtlDays));

        final String _redirect;
        if (redirectUrl.startsWith("/"))
            _redirect = redirectUrl;
        else
            _redirect = UriComponentsBuilder.fromUriString(redirectUrl)
                .queryParam("token", jwt)
                .queryParam("refreshToken", refreshToken)
                .build()
                .toUriString();
        getRedirectStrategy().sendRedirect(request, response, _redirect);
    }

}
