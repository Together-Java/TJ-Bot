package dev.midnightcoder.dashboard.identity.internal;

import dev.midnightcoder.dashboard.common.security.CookieHelper;
import dev.midnightcoder.dashboard.common.security.jwt.JwtService;
import dev.midnightcoder.dashboard.common.security.jwt.refresh.RefreshTokenService;
import dev.midnightcoder.dashboard.identity.ICustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    @Mock
    private ICustomUserDetailsService userDetailsService;
    @Mock
    private CookieHelper cookieHelper;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthController authController;

    @Test
    void redirectsAuthenticatedUsersToDashboard() {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken("user", null, List.of());

        assertEquals("redirect:/acp", authController.login(authentication));
    }
}
