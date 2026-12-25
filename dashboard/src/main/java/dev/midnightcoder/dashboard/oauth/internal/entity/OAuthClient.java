package dev.midnightcoder.dashboard.oauth.internal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-10-07
 */
@Entity
@Getter
@Table(name = "oauth2_registered_clients")
public class OAuthClient {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 100)
    private String clientId;

    private Instant clientIdIssuedAt;

    @Column(nullable = false, length = 200)
    private String clientSecret;

    private Instant clientSecretExpiresAt;

    @Column(nullable = false, length = 200)
    private String clientName;

    @Column(nullable = false, length = 1000)
    private String clientAuthenticationMethods;

    @Column(nullable = false, length = 1000)
    private String authorizationGrantTypes;

    @Column(length = 2000)
    private String redirectUris;

    @Column(length = 2000)
    private String postLogoutRedirectUris;

    @Column(nullable = false, length = 1000)
    private String scopes;

    @Column(length = 2000)
    private String clientSettings;

    @Column(length = 2000)
    private String tokenSettings;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public OAuthClient() {}

    public OAuthClient(String clientId, String clientSecret, String clientName, String redirectUris,
            String postLogoutRedirectUris, String scopes) {
        this.clientId = clientId;
        this.clientIdIssuedAt = Instant.now();
        this.clientSecret = clientSecret;
        this.clientSecretExpiresAt = null;
        this.clientName = clientName;
        this.clientAuthenticationMethods = "client_secret_basic,client_secret_post";
        this.authorizationGrantTypes = "authorization_code,refresh_token,client_credentials";
        this.redirectUris = redirectUris;
        this.postLogoutRedirectUris = postLogoutRedirectUris;
        this.scopes = scopes;
    }

    public OAuthClient(RegisteredClient registeredClient, String clientAuthenticationMethods,
            String authorizationGrantTypes, String redirectUris, String postLogoutRedirectUris,
            String scopes) {
        this.clientId = registeredClient.getClientId();
        this.clientIdIssuedAt = registeredClient.getClientIdIssuedAt();
        this.clientSecret = registeredClient.getClientSecret();
        this.clientSecretExpiresAt = registeredClient.getClientSecretExpiresAt();
        this.clientName = registeredClient.getClientName();
        this.clientAuthenticationMethods = clientAuthenticationMethods;
        this.authorizationGrantTypes = authorizationGrantTypes;
        this.redirectUris = redirectUris;
        this.postLogoutRedirectUris = postLogoutRedirectUris;
        this.scopes = scopes;
    }

    public void update(String clientName, String clientSecret, String redirectUris, String scopes) {
        this.clientName = clientName;
        if (clientSecret != null && !clientSecret.isBlank()) {
            this.clientSecret = clientSecret;
        }
        this.redirectUris = redirectUris;
        this.scopes = scopes;
    }
}
