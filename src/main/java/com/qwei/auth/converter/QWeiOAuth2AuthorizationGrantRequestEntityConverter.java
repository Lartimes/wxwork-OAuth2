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

package com.qwei.auth.converter;

import com.qwei.auth.constant.WeConstants;
import com.qwei.auth.util.RedisCacheUtil;
import com.qwei.auth.util.SuiteAccessTokenHttpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequestEntityConverter;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * @description： 发生在拿到授权码（code）之后，向授权服务器请求 access_token 之前
 */
//DefaultOAuth2TokenRequestParametersConverter
@Component
public class QWeiOAuth2AuthorizationGrantRequestEntityConverter extends OAuth2AuthorizationCodeGrantRequestEntityConverter {
    @Autowired
    private RedisCacheUtil redisCacheUtil;
    @Autowired
    private SuiteAccessTokenHttpUtil suiteAccessTokenHttpUtil;


    /**
     * <a href="https://developer.work.weixin.qq.com/document/path/91121">文档</a>
     * <br><br><br>
     * <a
     * href="https://qyapi.weixin.qq.com/cgi-bin/service/auth/getuserinfo3rd?suite_access_token=SUITE_ACCESS_TOKEN&code=CODE">url</a>
     */
    @Override
    public MultiValueMap<String, String> createParameters(OAuth2AuthorizationCodeGrantRequest authorizationCodeGrantRequest) {
        ClientRegistration clientRegistration = authorizationCodeGrantRequest.getClientRegistration();
        MultiValueMap<String, String> queryParameters = super.createParameters(authorizationCodeGrantRequest);
        queryParameters.add(OAuth2ParameterNames.GRANT_TYPE, authorizationCodeGrantRequest.getGrantType().getValue());
        OAuth2AuthorizationExchange authorizationExchange = authorizationCodeGrantRequest.getAuthorizationExchange();
        if (authorizationExchange == null) {
            throw new RuntimeException("authorizationExchange is null");
        }
        Set<String> scopes = authorizationExchange.getAuthorizationRequest().getScopes();
        //如果是企业微信的，就去拿suite_access_token
        if (scopes != null &&
                (scopes.contains("snsapi_base") || scopes.contains("snsapi_privateinfo"))) {
            OAuth2AuthorizationRequest authorizationRequest = authorizationExchange.getAuthorizationRequest();
            String clientId = authorizationRequest.getClientId();
            final String redisKey = WeConstants.WE_SUITE_ACCESS_TOKEN + clientId;
            String suiteAccessToken = redisCacheUtil.getKey(redisKey);
            if (!StringUtils.hasLength(suiteAccessToken)) {
                suiteAccessToken = suiteAccessTokenHttpUtil.getSuiteAccessToken(clientId, clientRegistration.getClientSecret());
                if (!StringUtils.hasText(suiteAccessToken)) {
                    throw new RuntimeException("suiteAccessToken is null");
                }
            }
            queryParameters.add("suite_access_token", suiteAccessToken);
            return queryParameters;
        }
        //====================不是微信的
        queryParameters.add(OAuth2ParameterNames.CODE, authorizationExchange.getAuthorizationResponse().getCode());
        String codeVerifier = authorizationExchange.getAuthorizationRequest()
                .getAttribute(PkceParameterNames.CODE_VERIFIER);
        String redirectUri = authorizationExchange.getAuthorizationRequest().getRedirectUri();
        if (redirectUri != null) {
            queryParameters.add(OAuth2ParameterNames.REDIRECT_URI, redirectUri);
        }
        if (!ClientAuthenticationMethod.CLIENT_SECRET_BASIC
                .equals(clientRegistration.getClientAuthenticationMethod())) {
            queryParameters.add(OAuth2ParameterNames.CLIENT_ID, clientRegistration.getClientId());
        }
        if (ClientAuthenticationMethod.CLIENT_SECRET_POST.equals(clientRegistration.getClientAuthenticationMethod())) {
            queryParameters.add(OAuth2ParameterNames.CLIENT_SECRET, clientRegistration.getClientSecret());
        }
        if (codeVerifier != null) {
            queryParameters.add(PkceParameterNames.CODE_VERIFIER, codeVerifier);
        }
        return queryParameters;
    }

}
