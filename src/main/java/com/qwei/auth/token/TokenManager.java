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

package com.qwei.auth.token;


import com.qwei.auth.bean.AccessToken;
import com.qwei.auth.bean.UserInfo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.tomcat.util.buf.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class TokenManager {

    public static final String USER_ID = "userId";
    public static final String USER_NAME = "username";
    public static final String ACCESS_TOKEN = "accessToken";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    protected static final String AUTHORITIES_KEY = "auth";
    private static final String TOKEN_PREFIX = "Bearer ";
    /**
     * jwt secretKey
     */
    @Value("${token.auth.token.secret-key:}")
    private String secretKey;
    /**
     * jwt token validity seconds
     */
    @Value("${token.auth.token.expire.seconds:18000}")
    private long tokenValidityInSeconds;
    private byte[] secretKeyBytes;

    public AccessToken createToken(UserInfo user) {
        return createToken(user, null);
    }

    public AccessToken createToken(UserInfo user, Collection<? extends GrantedAuthority> authorities) {
        long now = System.currentTimeMillis();
        Date validity;
        validity = new Date(now + tokenValidityInSeconds * 1000L);
        Map<String, Object> claims = new HashMap<>();
        claims.put(USER_ID, user.getUserId());
        claims.put(USER_NAME, user.getUsername());
        if (authorities != null) {
            claims.put(AUTHORITIES_KEY, StringUtils.join(Arrays.toString(Arrays.stream(authorities.toArray()).toArray(Object[]::new)), ","));
        }
        String token = Jwts.builder().setClaims(claims).setExpiration(validity)
                .signWith(Keys.hmacShaKeyFor(getSecretKeyBytes()), SignatureAlgorithm.HS256).compact();
        return new AccessToken(tokenValidityInSeconds, token);
    }

    private byte[] getSecretKeyBytes() {
        if (secretKeyBytes == null) {
            secretKeyBytes = Decoders.BASE64.decode(secretKey);
        }
        return secretKeyBytes;
    }

    public Authentication getAuthentication(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(getSecretKeyBytes()).build().parseClaimsJws(token).getBody();
        Collection<GrantedAuthority> authorities = AuthorityUtils.commaSeparatedStringToAuthorityList((String) claims.get(AUTHORITIES_KEY));
        Long userId = (Long) claims.get(USER_ID);
        String username = (String) claims.get(USER_NAME);
//        Date expiration = claims.getExpiration();
        UserInfo principal = new UserInfo(userId, username, "", authorities);
        return new UsernamePasswordAuthenticationToken(principal, "", authorities);
    }

    public void validateToken(String token) {
        Jwts.parserBuilder().setSigningKey(getSecretKeyBytes()).build().parseClaimsJws(token);
    }

    public String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (org.springframework.util.StringUtils.hasText(bearerToken)) {
            return bearerToken.startsWith(TOKEN_PREFIX) ? bearerToken.substring(TOKEN_PREFIX.length()) : bearerToken;
        }

        final String token = request.getParameter(ACCESS_TOKEN);
        if (org.springframework.util.StringUtils.hasText(token)) {
            return token.startsWith(TOKEN_PREFIX) ? token.substring(TOKEN_PREFIX.length()) : token;
        }
        return null;
    }

}
