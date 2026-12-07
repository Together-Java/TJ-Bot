package dev.midnightcoder.dashboard.common.security;

import dev.midnightcoder.dashboard.common.security.jwt.internal.JwtAuthFilter;
import dev.midnightcoder.dashboard.common.security.jwt.refresh.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.TimeUnit;

import static org.springframework.security.config.Customizer.withDefaults;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-27
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig implements WebMvcConfigurer {
    private static final String LOGIN_PATH = "/login";

    private final JwtAuthFilter jwtAuthFilter;
    private final CookieHelper cookieHelper;
    private final RefreshTokenService refreshTokenService;
    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/css/**", "/js/**", "/img/**")
            .addResourceLocations("classpath:/static/css/", "classpath:/static/js/",
                    "classpath:/static/img/")
            .setCacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic());
    }

    @Bean
    Customizer<HttpSecurity> httpSecurityCustomizer() {
        return http -> http.csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(
                    session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers("/auth/**", LOGIN_PATH, "/register")
                .permitAll()
                // Public pages we WANT everyone to GET
                .requestMatchers(HttpMethod.GET,
                        // Health checks
                        "/actuator/**",
                        // Resources that should be allowed
                        "/css/**", "/js/**", "/img/**", "/favicon.ico")
                .permitAll()
                .anyRequest()
                .authenticated())
            .formLogin(login -> login.loginPage(LOGIN_PATH)
                .defaultSuccessUrl("/acp", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout")
                .addLogoutHandler((request, response, _) -> {
                    cookieHelper.getCookie(request, CookieHelper.REFRESH_COOKIE)
                        .ifPresent(refreshTokenService::revokeCurrent);
                    cookieHelper.clearAuthCookies(response);
                })
                .logoutSuccessUrl(LOGIN_PATH)
                .permitAll())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint(LOGIN_PATH)))
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(withDefaults()))
            .oauth2Login(oauth2 -> oauth2.loginPage(LOGIN_PATH)
                .successHandler(oAuth2AuthenticationSuccessHandler)
                .permitAll())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.build();
    }
}
