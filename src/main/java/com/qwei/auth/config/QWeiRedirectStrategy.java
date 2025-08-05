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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.log.LogMessage;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.util.Map;

/**
 * 获取到client配置信息，拼接url向认证url发送请求
 **/
public class QWeiRedirectStrategy extends DefaultRedirectStrategy {

    private final HttpStatus statusCode = HttpStatus.FOUND;

    @Override
    public void sendRedirect(HttpServletRequest request, HttpServletResponse response, String url) throws IOException {
        StringBuilder redirectUrl = new StringBuilder(calculateRedirectUrl(request.getContextPath(), url));

        MultiValueMap<String, String> parameters = getParameters(request);
        for (String key : parameters.keySet()) {
            redirectUrl.append("&").append(key).append("=").append(parameters.get(key).get(0));
        }

        redirectUrl = new StringBuilder(response.encodeRedirectURL(redirectUrl.toString()));
        if (this.logger.isDebugEnabled()) {
            this.logger.debug(LogMessage.format("Redirecting to %s", redirectUrl.toString()));
        }
        if (this.statusCode == HttpStatus.FOUND) {
            response.sendRedirect(redirectUrl.toString());
        } else {
            response.setHeader(HttpHeaders.LOCATION, redirectUrl.toString());
            response.setStatus(this.statusCode.value());
            response.getWriter().flush();
        }
    }

    MultiValueMap<String, String> getParameters(HttpServletRequest request) {
        Map<String, String[]> parameterMap = request.getParameterMap();
        MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>(parameterMap.size());
        parameterMap.forEach((key, values) -> {
            for (String value : values) {
                parameters.add(key, value);
            }
        });
        return parameters;
    }

}
