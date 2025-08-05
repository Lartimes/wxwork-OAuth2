/*
 *
 *  * Copyright (c) 2025 - 2025 Lartimes
 *  * 保留所有权利。
 *  *
 *  * 本代码为个人开发成果，可用于非商业用途的学习和参考，
 *  * 未经本人许可，禁止用于商业项目或二次分发。
 *  * 联系方式:  Larimes2004@163.com
 *  * 个人主页:  https://github.com/Lartimes
 *
 */

package com.qwei.auth.config;


import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 企业微信config 加入scope限制
 */
//@RefreshScope
@Configuration
@ConfigurationProperties("qw.oauth2")
public class QWeiOauth2ConfigProperties implements InitializingBean {
    private final List<ClientRegistration> clientRegistrations = new ArrayList<>();
    /**
     * OAuth provider details.
     */
    private final Map<String, Provider> provider = new HashMap<>();
    /**
     * OAuth client registrations.
     */
    private final Map<String, Registration> registration = new HashMap<>();
    private Map<String, String> successUrls;

    public Map<String, String> getSuccessUrls() {
        return successUrls;
    }

    public void setSuccessUrls(Map<String, String> successUrls) {
        this.successUrls = successUrls;
    }

    public List<ClientRegistration> getClientRegistrations() {

        if (CollectionUtils.isEmpty(clientRegistrations)) {
            Set<String> providerSet = getProvider().keySet();
            Set<String> clientSet = getRegistration().keySet();
            if (!providerSet.containsAll(clientSet)) {
                throw new IllegalStateException("保持client 和 provider name配置一一对应");
            }
            ArrayList<ClientRegistration> arrayList = new ArrayList<>();
            providerSet.forEach(key -> {
                Provider provider = this.provider.get(key);
                Registration registration = this.registration.get(key);
                arrayList.add(ClientRegistration
                        .withRegistrationId(key)
                        .clientName(registration.clientName)
                        .clientId(registration.clientId)
                        .clientSecret(registration.clientSecret)
                        .authorizationGrantType(registration.authorizationGrantType == null ? AuthorizationGrantType.AUTHORIZATION_CODE
                                : registration.authorizationGrantType)
                        .scope(registration.scope)
                        .clientAuthenticationMethod(registration.clientAuthenticationMethod == null
                                ? ClientAuthenticationMethod.CLIENT_SECRET_POST : registration.clientAuthenticationMethod)
                        .redirectUri(registration.redirectUri)
                        .authorizationUri(provider.authorizationUri)
                        .tokenUri(provider.tokenUri)
                        .userInfoUri(provider.userInfoUri)
                        .jwkSetUri(provider.jwkSetUri)
                        .userNameAttributeName(provider.userNameAttribute)
                        .build()
                );

            });
            clientRegistrations.addAll(arrayList);
            return clientRegistrations;
        }
        return clientRegistrations;
    }

    public Map<String, Provider> getProvider() {
        return this.provider;
    }

    public Map<String, Registration> getRegistration() {
        return this.registration;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    public void validate() {
        getRegistration().forEach(this::validateRegistration);
    }

    private void validateRegistration(String id, Registration registration) {
        if (!StringUtils.hasText(registration.getClientId())) {
            throw new IllegalStateException("Client id of registration '%s' must not be empty.".formatted(id));
        }
        if (!(registration.getScope().contains("snsapi_privateinfo")
                || registration.getScope().contains("snsapi_base"))) {
            throw new IllegalStateException("scope of registration must be 'snsapi_privateinfo' , 'snsapi_base'.");
        }
    }


    public static class Registration {

        /**
         * Reference to the OAuth 2.0 provider to use. May reference an element from the 'provider' property or used one
         * of the commonly used providers (google, github, facebook, okta).
         */
        private String provider;

        /**
         * Client ID for the registration.
         */
        private String clientId;

        /**
         * Client secret of the registration.
         */
        private String clientSecret;

        /**
         * Client authentication method. May be left blank when using a pre-defined provider.
         */
        private ClientAuthenticationMethod clientAuthenticationMethod;

        /**
         * Authorization grant type. May be left blank when using a pre-defined provider.
         */
        private AuthorizationGrantType authorizationGrantType;

        /**
         * Redirect URI. May be left blank when using a pre-defined provider.
         */
        private String redirectUri;

        /**
         * Authorization scopes. When left blank the provider's default scopes, if any, will be used.
         */
        private Set<String> scope;

        /**
         * Client name. May be left blank when using a pre-defined provider.
         */
        private String clientName;

        public String getProvider() {
            return this.provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getClientId() {
            return this.clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return this.clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public ClientAuthenticationMethod getClientAuthenticationMethod() {
            return this.clientAuthenticationMethod;
        }

        public void setClientAuthenticationMethod(String clientAuthenticationMethod) {
            if (clientAuthenticationMethod == null) {
                this.clientAuthenticationMethod = ClientAuthenticationMethod.CLIENT_SECRET_POST;
                return;
            }
            this.clientAuthenticationMethod = new ClientAuthenticationMethod(clientAuthenticationMethod);

        }

        public AuthorizationGrantType getAuthorizationGrantType() {
            return this.authorizationGrantType;
        }

        public void setAuthorizationGrantType(String authorizationGrantType) {
            this.authorizationGrantType = new AuthorizationGrantType(authorizationGrantType);
        }

        public String getRedirectUri() {
            return this.redirectUri;
        }

        public void setRedirectUri(String redirectUri) {
            this.redirectUri = URLEncoder.encode(redirectUri, StandardCharsets.UTF_8);
        }

        public Set<String> getScope() {
            return this.scope;
        }

        public void setScope(Set<String> scope) {
            this.scope = scope;
        }

        public String getClientName() {
            return this.clientName;
        }

        public void setClientName(String clientName) {
            this.clientName = clientName;
        }


    }

    public static class Provider {

        /**
         * Authorization URI for the provider.
         */
        private String authorizationUri;

        /**
         * Token URI for the provider.
         */
        private String tokenUri;

        /**
         * User info URI for the provider.
         */
        private String userInfoUri;

        /**
         * User info authentication method for the provider.
         */
        private String userInfoAuthenticationMethod;

        /**
         * Name of the attribute that will be used to extract the username from the call to 'userInfoUri'.
         */
        private String userNameAttribute;

        /**
         * JWK set URI for the provider.
         */
        private String jwkSetUri;

        /**
         * URI that can either be an OpenID Connect discovery endpoint or an OAuth 2.0 Authorization Server Metadata
         * endpoint defined by RFC 8414.
         */
        private String issuerUri;

        public String getAuthorizationUri() {
            return this.authorizationUri;
        }

        public void setAuthorizationUri(String authorizationUri) {
            this.authorizationUri = authorizationUri;
        }

        public String getTokenUri() {
            return this.tokenUri;
        }

        public void setTokenUri(String tokenUri) {
            this.tokenUri = tokenUri;
        }

        public String getUserInfoUri() {
            return this.userInfoUri;
        }

        public void setUserInfoUri(String userInfoUri) {
            this.userInfoUri = userInfoUri;
        }

        public String getUserInfoAuthenticationMethod() {
            return this.userInfoAuthenticationMethod;
        }

        public void setUserInfoAuthenticationMethod(String userInfoAuthenticationMethod) {
            this.userInfoAuthenticationMethod = userInfoAuthenticationMethod;
        }

        public String getUserNameAttribute() {
            return this.userNameAttribute;
        }

        public void setUserNameAttribute(String userNameAttribute) {
            this.userNameAttribute = userNameAttribute;
        }

        public String getJwkSetUri() {
            return this.jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }

        public String getIssuerUri() {
            return this.issuerUri;
        }

        public void setIssuerUri(String issuerUri) {
            this.issuerUri = issuerUri;
        }

    }


}