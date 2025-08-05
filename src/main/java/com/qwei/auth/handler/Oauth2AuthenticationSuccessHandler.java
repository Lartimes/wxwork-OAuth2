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

package com.qwei.auth.handler;

import com.qwei.auth.bean.AccessToken;
import com.qwei.auth.bean.QwOauth2UserInfo;
import com.qwei.auth.bean.UserInfo;
import com.qwei.auth.config.QWeiOauth2ConfigProperties;
import com.qwei.auth.token.TokenManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AbstractAuthenticationTargetUrlRequestHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class Oauth2AuthenticationSuccessHandler extends AbstractAuthenticationTargetUrlRequestHandler implements AuthenticationSuccessHandler {

//    @Autowired
//    private SystemFeignClient systemFeignClient;


//    @Autowired
//    private WecomFeignClient wecomFeignClient;

    @Autowired
    private TokenManager tokenManager;

    @Autowired
    private QWeiOauth2ConfigProperties qWeiOauth2ConfigProperties;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        OAuth2AuthenticationToken oAuth2AuthenticationToken = (OAuth2AuthenticationToken) authentication;
        String clientId = oAuth2AuthenticationToken.getAuthorizedClientRegistrationId();
        OAuth2User tmpUser = oAuth2AuthenticationToken.getPrincipal();
        String openUserid = tmpUser.getAttribute("open_userid");
        boolean flag = false;
        if (!org.springframework.util.StringUtils.hasText(openUserid)) {
            openUserid = tmpUser.getAttribute("openid");
        }
        if (openUserid != null) {
            flag = true; //为企业微信用户
        }
        DefaultOidcUser principal = null;
        UserInfo userInfo = null;
        final String baseUrl = qWeiOauth2ConfigProperties.getSuccessUrls().get(clientId);
        if (flag) { //企业微信用户 ， open_userid /  openid 去判断是否存在
//            principal = new DefaultOidcUser(tmpUser.getAuthorities(),
//                    new OidcIdToken(openUserid, Instant.now(), Instant.now().plusSeconds(expiresIn),
//                            tmpUser.getAttributes()));
            //            openUserid
            List<Integer> department = tmpUser.getAttribute("department");
            String departmentStr = null;
            if (department != null && !department.isEmpty()) {
                departmentStr = department.stream().map(String::valueOf).collect(Collectors.joining(","));
            }
            QwOauth2UserInfo qwOauth2UserInfo = new QwOauth2UserInfo();
            qwOauth2UserInfo
                    .setCorpId(tmpUser.getAttribute("corpid"))
                    .setUserId(tmpUser.getAttribute("userid"))
                    .setUserName(tmpUser.getAttribute("name"))
                    .setDepartment(departmentStr)
                    .setGender(Integer.parseInt(tmpUser.getAttribute("gender") == null ?
                            "1" : Objects.requireNonNull(tmpUser.getAttribute("gender"))))
                    .setAvatar(tmpUser.getAttribute("avatar"))
                    .setQrCode(tmpUser.getAttribute("qr_code"))
                    .setOpenUserid(openUserid);
//            RestResult<WecomFeignClient.QwUserInfo> restResult = wecomFeignClient.getQwUser(qwOauth2UserInfo);
//            WecomFeignClient.QwUserInfo qwUser = restResult.getData();
//            if (qwUser != null) {
//            Map<?, ?> map = qwUser.extraMaps();
            userInfo = new UserInfo(1L, qwOauth2UserInfo.getUserName(),
                    qwOauth2UserInfo.getOpenUserid());
//                if ("YES".equals(map.get("ADMIN"))) {
//                    TODO adminBaseUrl
//                    sendRedirect(userInfo, testUrl, request, response, authentication);
//                } else {
            sendRedirect(userInfo, baseUrl, request, response, authentication);
//                }
            return;
//            }
//            RestResult<WecomFeignClient.QwUserInfo> qwUserRestResult = wecomFeignClient.addOrUpdateUser(qwOauth2UserInfo);
//            if (qwUserRestResult.getData() == null) {
//                throw new RuntimeException("服务暂时不可用");
//            }
//            qwUser = qwUserRestResult.getData();
//            userInfo = new UserInfo(qwUser.id(), qwUser.userName(), qwUser.openUserid());
//            Map<?, ?> map = qwUser.extraMaps();
//            if ("YES".equals(map.get("ADMIN"))) {
//                sendRedirect(userInfo, testUrl, request, response, authentication);
//            } else {
//                sendRedirect(userInfo, baseUrl, request, response, authentication);
//            }
//            return;
        }
        principal = (DefaultOidcUser) tmpUser;
        String sub = (String) principal.getClaims().get(StandardClaimNames.SUB);
        String name = (String) principal.getClaims().get(StandardClaimNames.NAME);
        String nickname = (String) principal.getClaims().get(StandardClaimNames.NICKNAME);
        String picture = (String) principal.getClaims().get(StandardClaimNames.PICTURE);
        if (!StringUtils.hasText(sub)) {
            throw new ServletException("sub is not allowed null");
        }
//        RestResult<SystemFeignClient.AccountInfo> accountInfoRestResult = systemFeignClient.oauth2Login(
//                new Oauth2UserInfo(clientId, sub, name, nickname, picture));
//        SystemFeignClient.AccountInfo data = Optional.ofNullable(accountInfoRestResult.getData()).orElseThrow();
//        userInfo = new UserInfo(data.accountId(), data.username(), data.password());
        sendRedirect(userInfo, baseUrl, request, response, authentication);
    }

    private void sendRedirect(UserInfo userInfo, String baseUrl, HttpServletRequest request, HttpServletResponse response,
                              Authentication authentication) throws IOException, ServletException {
        AccessToken token = tokenManager.createToken(userInfo);
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken =
                new UsernamePasswordAuthenticationToken(userInfo, "");
        SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
        String targetUrl = UriComponentsBuilder.fromUriString(baseUrl)
                .queryParam("accessToken", token.getToken())
                .build()
                .toUriString();
        setDefaultTargetUrl(targetUrl);
        handle(request, response, authentication);
    }

}
