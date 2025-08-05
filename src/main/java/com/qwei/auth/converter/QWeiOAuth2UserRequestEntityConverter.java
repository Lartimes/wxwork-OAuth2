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
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;
import java.util.Set;

/**
 * @description： OAuth2 用户信息请求（OAuth2UserRequest） 转换为实际发送给用户信息端点的 HTTP 请求实体（RequestEntity）。
 */
@Component
public class QWeiOAuth2UserRequestEntityConverter implements Converter<OAuth2UserRequest, RequestEntity<?>> {

    static final String OPEN_ID_KEY = "openid";
    @Autowired
    private RedisCacheUtil redisCacheUtil;

    @Autowired
    private SuiteAccessTokenHttpUtil suiteAccessTokenHttpUtil;

    //    https://developer.work.weixin.qq.com/document/path/91122
    @Override
    public RequestEntity<?> convert(OAuth2UserRequest userRequest) {
        ClientRegistration clientRegistration = userRequest.getClientRegistration();
        final String tokenValue = userRequest.getAccessToken().getTokenValue();
        String finalUrl = clientRegistration.getProviderDetails()
                .getUserInfoEndpoint().getUri();
        Set<String> scopes = clientRegistration.getScopes();
//        如果是微信用户
        Map<String, Object> additionalParameters = userRequest.getAdditionalParameters();
        MultiValueMap<String, String> formParameters = new LinkedMultiValueMap<>();
        if (scopes != null &&
                (scopes.contains("snsapi_base") || scopes.contains("snsapi_privateinfo"))) {
            final String clientId = clientRegistration.getClientId();
            final String redisKey = WeConstants.WE_SUITE_ACCESS_TOKEN + clientId;
            String suiteAccessToken = redisCacheUtil.getKey(redisKey);
            if (!StringUtils.hasLength(suiteAccessToken)) {
                final String clientSecret = clientRegistration.getClientSecret();
                suiteAccessToken = suiteAccessTokenHttpUtil.getSuiteAccessToken(clientId, clientSecret);
                if (StringUtils.hasText(suiteAccessToken)) {
                    throw new RuntimeException("suiteAccessToken is null or empty");
                }
            }
            finalUrl += "?suite_access_token=" + suiteAccessToken;
//            formParameters.add("userid", (String) additionalParameters.getOrDefault("userid",
//                    additionalParameters.get("openid"))); //先userid(企业) 后openid(个人)
            formParameters.add("lang", "zh_CN");
            URI uri = UriComponentsBuilder.fromUriString(finalUrl)
                    .queryParams(formParameters).build().toUri();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, String> requestBody = Map.of("user_ticket", tokenValue);
            return new RequestEntity<>(requestBody, headers, HttpMethod.POST, uri);
        }
        formParameters.add(OAuth2ParameterNames.ACCESS_TOKEN, tokenValue);
        formParameters.add(OPEN_ID_KEY, (String) additionalParameters.get(OPEN_ID_KEY));
        formParameters.add("lang", "zh_CN");
        URI uri = UriComponentsBuilder.fromUriString(finalUrl).queryParams(formParameters).build().toUri();
        return new RequestEntity<>(HttpMethod.GET, uri);
    }

}
