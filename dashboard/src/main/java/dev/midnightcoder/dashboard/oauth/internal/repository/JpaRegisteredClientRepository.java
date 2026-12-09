package dev.midnightcoder.dashboard.oauth.internal.repository;

import dev.midnightcoder.dashboard.oauth.internal.entity.OAuthClient;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.stream.Collectors;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
@Component
@NullMarked
@RequiredArgsConstructor
public class JpaRegisteredClientRepository implements RegisteredClientRepository {

    private final OAuthClientRepository repository;

    @Override
    public void save(RegisteredClient registeredClient) {
        var entity = toEntity(registeredClient);
        repository.save(entity);
    }

    @Override
    @Nullable
    public RegisteredClient findById(String id) {
        return repository.findById(id).map(this::toObject).orElse(null);
    }

    @Override
    @Nullable
    public RegisteredClient findByClientId(String clientId) {
        return repository.findByClientId(clientId).map(this::toObject).orElse(null);
    }

    private RegisteredClient toObject(OAuthClient entity) {
        var clientAuthMethods =
                StringUtils.commaDelimitedListToSet(entity.getClientAuthenticationMethods())
                    .stream()
                    .map(ClientAuthenticationMethod::new)
                    .collect(Collectors.toSet());

        var grantTypes = StringUtils.commaDelimitedListToSet(entity.getAuthorizationGrantTypes())
            .stream()
            .map(AuthorizationGrantType::new)
            .collect(Collectors.toSet());

        var redirectUris = StringUtils.commaDelimitedListToSet(entity.getRedirectUris());
        var postLogoutRedirectUris =
                StringUtils.commaDelimitedListToSet(entity.getPostLogoutRedirectUris());
        var scopes = StringUtils.commaDelimitedListToSet(entity.getScopes());

        return RegisteredClient.withId(entity.getId())
            .clientId(entity.getClientId())
            .clientIdIssuedAt(entity.getClientIdIssuedAt())
            .clientSecret(entity.getClientSecret())
            .clientSecretExpiresAt(entity.getClientSecretExpiresAt())
            .clientName(entity.getClientName())
            .clientAuthenticationMethods(methods -> methods.addAll(clientAuthMethods))
            .authorizationGrantTypes(types -> types.addAll(grantTypes))
            .redirectUris(uris -> uris.addAll(redirectUris))
            .postLogoutRedirectUris(uris -> uris.addAll(postLogoutRedirectUris))
            .scopes(s -> s.addAll(scopes))
            .clientSettings(ClientSettings.builder()
                .requireAuthorizationConsent(true)
                .requireProofKey(true)
                .build())
            .tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofHours(1))
                .refreshTokenTimeToLive(Duration.ofDays(30))
                .reuseRefreshTokens(false)
                .build())
            .build();
    }

    private OAuthClient toEntity(RegisteredClient registeredClient) {
        var clientAuthMethods = registeredClient.getClientAuthenticationMethods()
            .stream()
            .map(ClientAuthenticationMethod::getValue)
            .collect(Collectors.joining(","));

        var grantTypes = registeredClient.getAuthorizationGrantTypes()
            .stream()
            .map(AuthorizationGrantType::getValue)
            .collect(Collectors.joining(","));

        var redirectUris = String.join(",", registeredClient.getRedirectUris());
        var postLogoutRedirectUris = String.join(",", registeredClient.getPostLogoutRedirectUris());
        var scopes = String.join(",", registeredClient.getScopes());

        return new OAuthClient(registeredClient, clientAuthMethods, grantTypes, redirectUris,
                postLogoutRedirectUris, scopes);
    }
}
