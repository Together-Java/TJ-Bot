package dev.midnightcoder.dashboard.common.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-01-03
 */
@Component
public class CookieHelper {
    private static final String SET_COOKIE_HEADER = "Set-Cookie";

    public static final String ACCESS_COOKIE = "mt_at";
    public static final String REFRESH_COOKIE = "mt_rt";
    public static final boolean HTTP_ONLY = true;

    @Value("${security.cookies.secure:true}")
    private boolean secureCookies;

    @Value("${security.cookies.domain:}")
    private String cookieDomain; // nullable

    public void setAccessCookie(HttpServletResponse response, String token, Duration ttl) {
        ResponseCookie cookie = baseCookieBuilder(ACCESS_COOKIE, token).path("/")
            .maxAge(ttl)
            .httpOnly(HTTP_ONLY)
            .build();
        response.addHeader(SET_COOKIE_HEADER, cookie.toString());
    }

    public void setRefreshCookie(HttpServletResponse response, String token, Duration ttl) {
        // Scope refresh cookie to / so it's sent on all requests
        ResponseCookie cookie = baseCookieBuilder(REFRESH_COOKIE, token).path("/")
            .maxAge(ttl)
            .httpOnly(HTTP_ONLY)
            .build();
        response.addHeader(SET_COOKIE_HEADER, cookie.toString());
    }

    public void clearAuthCookies(HttpServletResponse response) {
        // Clear access token at common paths to cover any legacy path differences
        ResponseCookie atRoot = baseCookieBuilder(ACCESS_COOKIE, "").path("/")
            .maxAge(Duration.ZERO)
            .httpOnly(HTTP_ONLY)
            .build();
        ResponseCookie atAuth = baseCookieBuilder(ACCESS_COOKIE, "").path("/auth")
            .maxAge(Duration.ZERO)
            .httpOnly(HTTP_ONLY)
            .build();

        // Clear refresh token at both /auth (current) and / (legacy safeguard)
        ResponseCookie rtAuth = baseCookieBuilder(REFRESH_COOKIE, "").path("/auth")
            .maxAge(Duration.ZERO)
            .httpOnly(HTTP_ONLY)
            .build();
        ResponseCookie rtRoot = baseCookieBuilder(REFRESH_COOKIE, "").path("/")
            .maxAge(Duration.ZERO)
            .httpOnly(HTTP_ONLY)
            .build();

        response.addHeader(SET_COOKIE_HEADER, atRoot.toString());
        response.addHeader(SET_COOKIE_HEADER, atAuth.toString());
        response.addHeader(SET_COOKIE_HEADER, rtAuth.toString());
        response.addHeader(SET_COOKIE_HEADER, rtRoot.toString());
    }

    public Optional<String> getCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null)
            return Optional.empty();
        return Arrays.stream(cookies)
            .filter(c -> name.equals(c.getName()))
            .map(Cookie::getValue)
            .findFirst();
    }

    private ResponseCookie.ResponseCookieBuilder baseCookieBuilder(String name, String value) {
        // Browsers reject "SameSite=None" cookies that are not also marked "Secure", so when
        // running without HTTPS (e.g. local development over http://localhost) we must fall
        // back to "Lax", otherwise the cookie is silently dropped and the user appears logged
        // out right after authenticating.
        var sameSite = secureCookies ? "None" : "Lax";
        var b = ResponseCookie.from(name, value).secure(secureCookies).sameSite(sameSite);
        if (cookieDomain != null)
            b.domain(cookieDomain);
        return b;
    }
}
