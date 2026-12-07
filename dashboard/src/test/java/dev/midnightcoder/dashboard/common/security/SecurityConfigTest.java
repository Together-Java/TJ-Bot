package dev.midnightcoder.dashboard.common.security;

import dev.midnightcoder.dashboard.common.security.jwt.internal.JwtAuthFilter;
import dev.midnightcoder.dashboard.common.security.jwt.refresh.RefreshTokenService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityConfigTest {
    @Test
    void persistsCsrfTokenInCookieAcrossStatelessRequests() {
        var repository = SecurityConfig.csrfTokenRepository();
        var getRequest = new MockHttpServletRequest();
        var getResponse = new MockHttpServletResponse();
        var token = repository.generateToken(getRequest);

        repository.saveToken(token, getRequest, getResponse);

        var cookieHeader = getResponse.getHeader("Set-Cookie");
        assertNotNull(cookieHeader);
        var cookieValue = cookieHeader.substring("XSRF-TOKEN=".length(), cookieHeader.indexOf(';'));

        var postRequest = new MockHttpServletRequest();
        postRequest.setCookies(new Cookie("XSRF-TOKEN", cookieValue));

        assertEquals(token.getToken(), repository.loadToken(postRequest).getToken());
    }

    @Test
    void appliesSecurityCustomizerToFilterChain() throws Exception {
        var http = mock(HttpSecurity.class);
        var filterChain = mock(DefaultSecurityFilterChain.class);
        when(http.sessionManagement(any())).thenReturn(http);
        when(http.csrf(any())).thenReturn(http);
        when(http.authorizeHttpRequests(any())).thenReturn(http);
        when(http.formLogin(any())).thenReturn(http);
        when(http.logout(any())).thenReturn(http);
        when(http.exceptionHandling(any())).thenReturn(http);
        when(http.oauth2ResourceServer(any())).thenReturn(http);
        when(http.oauth2Login(any())).thenReturn(http);
        when(http.addFilterBefore(any(), any())).thenReturn(http);
        when(http.build()).thenReturn(filterChain);

        var config = new SecurityConfig(mock(JwtAuthFilter.class), mock(CookieHelper.class),
                mock(RefreshTokenService.class), mock(OAuth2AuthenticationSuccessHandler.class));

        assertSame(filterChain, config.securityFilterChain(http));

        verify(http).csrf(any());
        verify(http).addFilterBefore(any(), eq(UsernamePasswordAuthenticationFilter.class));
    }
}
