package com.pelmeshkin.webAuth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;

import java.util.UUID;

@Configuration
public class OAuthConfig {

    @Bean
    public RegisteredClientRepository registeredClientRepository() {
        RegisteredClient flarumClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("flarum-client")
                .clientSecret("{noop}flarum-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("https://lumos.developer.li/")
                .scope("read")
                .build();

        return new InMemoryRegisteredClientRepository(flarumClient);
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
                .issuer("https://lumos.developer.li/")
                .build();
    }
}