package dev.midnightcoder.dashboard.oauth.internal.service;

import dev.midnightcoder.dashboard.identity.IIdentityService;
import dev.midnightcoder.dashboard.oauth.IOAuthService;
import dev.midnightcoder.dashboard.oauth.dto.OAuthClientRegistrationRequest;
import dev.midnightcoder.dashboard.oauth.dto.OAuthClientResponse;
import dev.midnightcoder.dashboard.oauth.dto.UserInfoResponse;
import dev.midnightcoder.dashboard.oauth.internal.entity.OAuthClient;
import dev.midnightcoder.dashboard.oauth.internal.repository.OAuthClientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
@Service
@RequiredArgsConstructor
class OAuthService implements IOAuthService {

    private final OAuthClientRepository repository;
    private final IIdentityService identityService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public OAuthClientResponse registerClient(OAuthClientRegistrationRequest request) {
        var clientId = "mc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        var rawSecret = "mcs_" + UUID.randomUUID().toString().replace("-", "");
        var encodedSecret = passwordEncoder.encode(rawSecret);

        var scopes = request.scopes() != null && !request.scopes().isEmpty()
                ? String.join(",", request.scopes())
                : "openid,profile,email";

        var client = new OAuthClient(clientId, encodedSecret, request.clientName(),
                request.redirectUri(), request.redirectUri(), scopes);

        var saved = repository.save(client);

        return new OAuthClientResponse(saved.getId(), saved.getClientId(), rawSecret,
                saved.getClientName(), StringUtils.commaDelimitedListToSet(saved.getRedirectUris()),
                StringUtils.commaDelimitedListToSet(saved.getScopes()));
    }

    @Override
    public Optional<OAuthClientResponse> findClientByClientId(String clientId) {
        return repository.findByClientId(clientId)
            .map(client -> new OAuthClientResponse(client.getId(), client.getClientId(), null,
                    client.getClientName(),
                    StringUtils.commaDelimitedListToSet(client.getRedirectUris()),
                    StringUtils.commaDelimitedListToSet(client.getScopes())));
    }

    @Override
    public List<OAuthClientResponse> findAllClients() {
        return repository.findAll()
            .stream()
            .map(client -> new OAuthClientResponse(client.getId(), client.getClientId(), null,
                    client.getClientName(),
                    StringUtils.commaDelimitedListToSet(client.getRedirectUris()),
                    StringUtils.commaDelimitedListToSet(client.getScopes())))
            .toList();
    }

    @Override
    public UserInfoResponse getUserInfo(String emailOrId) {
        var user = identityService.findUserByEmail(emailOrId)
            .or(() -> identityService.findUserByNicknameOrNull(emailOrId))
            .orElseGet(() -> identityService.findUserById(emailOrId));

        return new UserInfoResponse(user.id(), user.nickname(), user.email(), user.nickname(),
                user.avatarUrl(), List.of("ROLE_USER"));
    }
}
