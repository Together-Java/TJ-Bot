package dev.midnightcoder.dashboard.oauth;

import dev.midnightcoder.dashboard.oauth.dto.OAuthClientRegistrationRequest;
import dev.midnightcoder.dashboard.oauth.dto.OAuthClientResponse;
import dev.midnightcoder.dashboard.oauth.dto.UserInfoResponse;

import java.util.List;
import java.util.Optional;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
public interface IOAuthService {

    OAuthClientResponse registerClient(OAuthClientRegistrationRequest request);

    Optional<OAuthClientResponse> findClientByClientId(String clientId);

    List<OAuthClientResponse> findAllClients();

    UserInfoResponse getUserInfo(String emailOrId);
}
