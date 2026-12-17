package com.familymenu.web.security;

import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * JWT 令牌生成与解析。
 */
@Component
public class JwtTokenProvider {

    private static final String CLAIM_USERNAME = "username";

    private final SecretKey secretKey;

    private final long expirationMillis;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = jwtProperties.getExpiration();
    }

    /**
     * 生成 JWT 令牌，subject 为用户 ID。
     */
    public String generateToken(Long userId, String username) {
        Date now = new Date();
        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMillis));
        if (username != null && !username.isBlank()) {
            builder.claim(CLAIM_USERNAME, username);
        }
        return builder.signWith(secretKey).compact();
    }

    /**
     * 校验并解析令牌，返回用户 ID。
     *
     * @throws BusinessException 令牌无效或已过期时抛出
     */
    public Long parseUserId(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
    }
}
