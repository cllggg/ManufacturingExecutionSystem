package com.mes.common.config.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long expiration;
    private final long refreshExpiration;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration,
            @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
        this.refreshExpiration = refreshExpiration;
    }

    public String createToken(Long userId, String username,
                              String roleCode, String dataScope,
                              Long employeeId, Long teamId, Long lineId, String tenantId,
                              java.util.List<String> permissions) {
        Date now = new Date();
        io.jsonwebtoken.JwtBuilder b = Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("roleCode", roleCode)
                .claim("dataScope", dataScope)
                .claim("employeeId", employeeId)
                .claim("teamId", teamId)
                .claim("lineId", lineId)
                .claim("tenantId", tenantId);
        if (permissions != null && !permissions.isEmpty()) {
            b.claim("perms", permissions);
        }
        return b.issuedAt(now)
                .expiration(new Date(now.getTime() + expiration))
                .signWith(key)
                .compact();
    }

    public String createRefreshToken(Long userId, String username) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshExpiration))
                .signWith(key)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Claims getClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public Long getUserId(String token) {
        return getClaims(token).get("userId", Long.class);
    }
    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }
    public String getRoleCode(String token) {
        return getClaims(token).get("roleCode", String.class);
    }
    public String getDataScope(String token) {
        return getClaims(token).get("dataScope", String.class);
    }
    public Long getEmployeeId(String token) {
        return getClaims(token).get("employeeId", Long.class);
    }
    public Long getTeamId(String token) {
        return getClaims(token).get("teamId", Long.class);
    }
    public Long getLineId(String token) {
        return getClaims(token).get("lineId", Long.class);
    }
    public String getTenantId(String token) {
        return getClaims(token).get("tenantId", String.class);
    }
}
