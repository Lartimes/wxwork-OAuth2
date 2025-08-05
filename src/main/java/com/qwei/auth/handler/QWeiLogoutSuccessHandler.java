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

import com.qwei.auth.rest.RestResultUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import java.io.IOException;

public class QWeiLogoutSuccessHandler implements LogoutSuccessHandler {

    HttpMessageConverter<Object> httpMessageConverter = new MappingJackson2HttpMessageConverter();

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        ServletServerHttpResponse httpResponse = new ServletServerHttpResponse(response);
        httpMessageConverter.write(RestResultUtils.success(), MediaType.APPLICATION_JSON, httpResponse);
    }
}
