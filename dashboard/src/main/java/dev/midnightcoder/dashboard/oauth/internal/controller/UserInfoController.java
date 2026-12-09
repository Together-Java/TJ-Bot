package dev.midnightcoder.dashboard.oauth.internal.controller;

import dev.midnightcoder.dashboard.oauth.IOAuthService;
import dev.midnightcoder.dashboard.oauth.dto.UserInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
@RestController
@RequiredArgsConstructor
public class UserInfoController {

    private final IOAuthService service;

    @GetMapping({"/oauth2/userinfo", "/api/oauth/userinfo"})
    public ResponseEntity<UserInfoResponse> getUserInfo(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        var userInfo = service.getUserInfo(authentication.getName());
        return ResponseEntity.ok(userInfo);
    }
}
