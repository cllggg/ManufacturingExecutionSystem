package com.mes.common.config.websocket;

import com.mes.common.config.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手鉴权拦截器
 *  - 客户端通过 URL Query 传 token：ws://host/ws/notify?token=xxx
 *  - 校验通过后，把 userId/roleCode/dataScope/employeeId/teamId/lineId 写入 attributes
 *  - 失败：返回 false 拒绝连接
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servlet)) {
            log.warn("WS handshake rejected: not a servlet request");
            return false;
        }
        HttpServletRequest req = servlet.getServletRequest();
        // 1) 优先从 URL Query 取 token
        String token = req.getParameter("token");
        // 2) 兜底：从 Sec-WebSocket-Protocol 头取（前端 SockJS 场景可能用此通道）
        if (token == null || token.isEmpty()) {
            String protocol = req.getHeader("Sec-WebSocket-Protocol");
            if (protocol != null && protocol.startsWith("Bearer ")) {
                token = protocol.substring(7);
            }
        }
        if (token == null || token.isEmpty()) {
            log.warn("WS handshake rejected: missing token from {}", getClientIp(req));
            response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return false;
        }
        if (!jwtTokenProvider.validateToken(token)) {
            log.warn("WS handshake rejected: invalid/expired token from {}", getClientIp(req));
            response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return false;
        }
        // 3) 把用户上下文写入 attributes，供 handler 使用
        try {
            Claims c = jwtTokenProvider.getClaims(token);
            attributes.put("userId",      c.get("userId", Long.class));
            attributes.put("username",    c.getSubject());
            attributes.put("roleCode",    c.get("roleCode", String.class));
            attributes.put("dataScope",   c.get("dataScope", String.class));
            attributes.put("employeeId",  c.get("employeeId", Long.class));
            attributes.put("teamId",      c.get("teamId", Long.class));
            attributes.put("lineId",      c.get("lineId", Long.class));
            attributes.put("tenantId",    c.get("tenantId", String.class));
            log.info("WS handshake ok: userId={}, role={}, dataScope={}",
                    c.get("userId", Long.class), c.get("roleCode", String.class), c.get("dataScope", String.class));
            return true;
        } catch (Exception e) {
            log.error("WS handshake rejected: parse claims failed", e);
            response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        if (exception != null) {
            log.warn("WS handshake after-handshake exception: {}", exception.getMessage());
        }
    }

    private String getClientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) return xff.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
