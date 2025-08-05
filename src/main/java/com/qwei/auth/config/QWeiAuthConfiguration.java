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

import com.qwei.auth.converter.QWeiMapOAuth2AccessTokenResponseConverter;
import com.qwei.auth.converter.QWeiOAuth2AuthorizationGrantRequestEntityConverter;
import com.qwei.auth.converter.QWeiOAuth2UserRequestEntityConverter;
import com.qwei.auth.endpoint.QwOAuth2AuthorizationRequestResolver;
import com.qwei.auth.handler.JwtAuthenticationFailureHandler;
import com.qwei.auth.handler.JwtAuthenticationSuccessHandler;
import com.qwei.auth.handler.Oauth2AuthenticationSuccessHandler;
import com.qwei.auth.handler.QWeiLogoutSuccessHandler;
import com.qwei.auth.provider.QWeiAuthenticationProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;

/**
 * @see org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter
 * @see org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter
 * @see org.springframework.security.oauth2.client.authentication.OAuth2LoginAuthenticationProvider
 * @see org.springframework.security.oauth2.client.authentication.OAuth2AuthorizationCodeAuthenticationProvider
 * @see org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient
 */
@Configuration
@EnableWebSecurity
public class QWeiAuthConfiguration {

    private final QWeiOauth2ConfigProperties qWeiOauth2ConfigProperties;

    public QWeiAuthConfiguration(QWeiOauth2ConfigProperties qWeiOauth2ConfigProperties) {
        this.qWeiOauth2ConfigProperties = qWeiOauth2ConfigProperties;
    }

    @Bean
    public DefaultOAuth2UserService defaultOAuth2UserService() {
        DefaultOAuth2UserService defaultOAuth2UserService = new DefaultOAuth2UserService();
        defaultOAuth2UserService.setRequestEntityConverter(
                qwOAuth2UserRequestEntityConverter()
        );
        return defaultOAuth2UserService;
    }

    @Bean
    QWeiOAuth2UserRequestEntityConverter qwOAuth2UserRequestEntityConverter() {
        return new QWeiOAuth2UserRequestEntityConverter();
    }

    @Bean
    public DefaultAuthorizationCodeTokenResponseClient defaultAuthorizationCodeTokenResponseClient() {
        DefaultAuthorizationCodeTokenResponseClient responseClient = new DefaultAuthorizationCodeTokenResponseClient();
        responseClient.setRequestEntityConverter(qwOAuth2AuthorizationGrantRequestEntityConverter());
//        注入自定义解析
        OAuth2AccessTokenResponseHttpMessageConverter converter = new OAuth2AccessTokenResponseHttpMessageConverter();
        converter.setAccessTokenResponseConverter(
                new QWeiMapOAuth2AccessTokenResponseConverter()
        );
        RestTemplate restTemplate = new RestTemplate(
                Arrays.asList(new FormHttpMessageConverter(),
                        converter));
        restTemplate.setErrorHandler(new OAuth2ErrorResponseErrorHandler());
        responseClient.setRestOperations(restTemplate);
        return responseClient;
    }

    @Bean
    QWeiOAuth2AuthorizationGrantRequestEntityConverter qwOAuth2AuthorizationGrantRequestEntityConverter() {
        return new QWeiOAuth2AuthorizationGrantRequestEntityConverter();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests((authorize) -> authorize.anyRequest().authenticated())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(formLoginConfigurer -> formLoginConfigurer.successHandler(jwtAuthenticationSuccessHandler())
                        .failureHandler(jwtAuthenticationFailureHandler())
                )
                .sessionManagement((session) ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .logout(logout ->
                        logout.logoutSuccessHandler(new QWeiLogoutSuccessHandler()))
                .oauth2Login(
                        (oauth2LoginConfig) ->
                                oauth2LoginConfig.authorizationEndpoint((authorizationEndpointConfig)
                                                -> authorizationEndpointConfig
                                                .authorizationRequestResolver(qwOAuth2AuthorizationRequestResolver())
                                                .authorizationRedirectStrategy(new QWeiRedirectStrategy())
                                                .authorizationRequestRepository(redisOAuth2AuthorizationRequestRepository())
                                        )
                                        .successHandler(oauth2AuthenticationSuccessHandler())

                )
        ;
        return http.build();
    }

    @Bean
    public JwtAuthenticationSuccessHandler jwtAuthenticationSuccessHandler() {
        return new JwtAuthenticationSuccessHandler();
    }

    @Bean
    public JwtAuthenticationFailureHandler jwtAuthenticationFailureHandler() {
        return new JwtAuthenticationFailureHandler();
    }

    @Bean
    public QwOAuth2AuthorizationRequestResolver qwOAuth2AuthorizationRequestResolver() {
        return new QwOAuth2AuthorizationRequestResolver(clientRegistrationRepository(), "/oauth2/authorization");
    }

    @Bean
    RedisOAuth2AuthorizationRequestRepository redisOAuth2AuthorizationRequestRepository() {
        return new RedisOAuth2AuthorizationRequestRepository();
    }

    @Bean
    Oauth2AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler() {
        return new Oauth2AuthenticationSuccessHandler();
    }

    @Bean
    @ConditionalOnMissingBean(ClientRegistrationRepository.class)
    InMemoryClientRegistrationRepository clientRegistrationRepository() {
        return new InMemoryClientRegistrationRepository(qWeiOauth2ConfigProperties.getClientRegistrations());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        DelegatingPasswordEncoder delegatingPasswordEncoder = (DelegatingPasswordEncoder) PasswordEncoderFactories.createDelegatingPasswordEncoder();
        delegatingPasswordEncoder.setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder());
        return delegatingPasswordEncoder;
    }

    @Bean
    public QWeiAuthenticationProvider qwchatAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        QWeiAuthenticationProvider qwchatAuthenticationProvider = new QWeiAuthenticationProvider(userDetailsService);
        qwchatAuthenticationProvider.setPasswordEncoder(passwordEncoder);
        return qwchatAuthenticationProvider;
    }

}
