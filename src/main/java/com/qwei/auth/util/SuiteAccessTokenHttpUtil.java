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

package com.qwei.auth.util;

import com.qwei.auth.constant.WeConstants;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


@Component
public class SuiteAccessTokenHttpUtil {

    private final RedisCacheUtil redisCacheUtil;

    public SuiteAccessTokenHttpUtil(RedisCacheUtil redisCacheUtil) {
        this.redisCacheUtil = redisCacheUtil;
    }


    public String getSuiteAccessToken(String clientId, String secret) {
        final String redisKey = WeConstants.WE_SUITE_ACCESS_TOKEN + clientId;
        String suiteAccessToken = redisCacheUtil.getKey(redisKey);
        if (!StringUtils.hasText(suiteAccessToken)) {
            String suite_ticket = redisCacheUtil.getKey(WeConstants.WE_SUITE_TICKET + clientId);
            if (!StringUtils.hasText(suite_ticket)) {
                throw new RuntimeException("suite_ticket is null");
            }
            Map<?, ?> map = SuiteAccessTokenHttpUtil.fetchSuiteAccessToken(clientId, secret, suite_ticket);
            suiteAccessToken = map.get("suite_access_token").toString();
            long expiresIn = Long.parseLong(map.get("expires_in").toString());
            if (suiteAccessToken == null) {
                throw new RuntimeException("suite_access_token is null");
            }
            redisCacheUtil.set(redisKey, suiteAccessToken, expiresIn);
            return suiteAccessToken;
        }
        return suiteAccessToken;
    }


    // 发送POST请求获取suite_access_token
    public static Map<?, ?> fetchSuiteAccessToken(String suiteId, String suiteSecret, String suiteTicket) {
        RestTemplate restTemplate = new RestTemplate();
        Map<String, String> requestBody = new HashMap<>();
        requestBody.put("suite_id", suiteId);         // 企业微信套件ID
        requestBody.put("suite_secret", suiteSecret); // 套件密钥
        requestBody.put("suite_ticket", suiteTicket); // 套件ticket
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(requestBody, headers);
        String apiUrl = "https://qyapi.weixin.qq.com/cgi-bin/service/get_suite_token";
        ResponseEntity<Map> response = restTemplate.postForEntity(
                apiUrl,
                requestEntity,
                Map.class
        );
        if (response.getStatusCode().is2xxSuccessful()) {
            Map<?, ?> responseBody = response.getBody();
            if (responseBody != null && (!responseBody.containsKey("errcode") ||
                    ("0".equals(responseBody.get("errcode").toString())))) {
                return responseBody;
            } else {
                throw new RuntimeException("获取失败: " + Objects.requireNonNull(responseBody).get("errmsg"));
            }
        } else {
            throw new RuntimeException("请求失败，状态码: " + response.getStatusCode());
        }
    }


}
