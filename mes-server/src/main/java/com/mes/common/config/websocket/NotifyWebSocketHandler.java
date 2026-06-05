package com.mes.common.config.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 业务通知 WebSocket 处理器
 *  - 端点：/ws/notify
 *  - 握手阶段由 JwtHandshakeInterceptor 注入用户上下文（userId/roleCode/dataScope/teamId/lineId）
 *  - 推送策略：
 *      1) broadcastToAll(data)              - 全量广播（如系统级公告）
 *      2) broadcastToUsers(ids, data)      - 指定 userId 列表定向
 *      3) broadcastByRole(roleCode, data)   - 指定角色全员（如所有车间主任）
 *      4) broadcast(data) 默认行为          - 兼容旧调用：全量广播
 *  - 判定规则：默认按"角色可全见 + dataScope(all) + SYS_ADMIN"放行，否则按 dataScope=team/self 过滤目标
 */
@Slf4j
@Component
public class NotifyWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public NotifyWebSocketHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // 校验是否携带了鉴权上下文（JwtHandshakeInterceptor 注入的 attributes）
        Object uid = session.getAttributes().get("userId");
        if (uid == null) {
            log.warn("Notify-WS rejected: missing auth context, close session {}", session.getId());
            try { session.close(CloseStatus.NOT_ACCEPTABLE); } catch (Exception ignored) {}
            return;
        }
        sessions.put(session.getId(), session);
        log.info("Notify-WS connected: sessionId={}, userId={}, role={}",
                session.getId(), uid, session.getAttributes().get("roleCode"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        log.info("Notify-WS disconnected: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if ("ping".equals(payload) || "PING".equals(payload)) {
            session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
        }
    }

    /** 全量广播：适用于全局公告、SYS_ADMIN 强提示 */
    public void broadcastToAll(Object data) {
        send(sessions.values(), data, "ALL");
    }

    /** 兼容旧 API：默认按全量广播 */
    public void broadcast(Object data) {
        broadcastToAll(data);
    }

    /** 定向推送到指定 userId 列表 */
    public void broadcastToUsers(Set<Long> userIds, Object data) {
        if (userIds == null || userIds.isEmpty()) return;
        var targets = sessions.values().stream()
                .filter(s -> {
                    Object uid = s.getAttributes().get("userId");
                    return uid instanceof Long && userIds.contains((Long) uid);
                })
                .collect(Collectors.toList());
        send(targets, data, "USER_SET(" + userIds.size() + ")");
    }

    /** 推送到指定角色的所有在线用户 */
    public void broadcastByRole(String roleCode, Object data) {
        if (roleCode == null || roleCode.isEmpty()) return;
        var targets = sessions.values().stream()
                .filter(s -> roleCode.equalsIgnoreCase(String.valueOf(s.getAttributes().get("roleCode"))))
                .collect(Collectors.toList());
        send(targets, data, "ROLE(" + roleCode + ")");
    }

    /**
     * 业务范围推送（按车间/班组/产线 + dataScope 过滤）：
     *  - targetTeamId / targetLineId 为 null 时：所有 dataScope=all 与 SYS_ADMIN 可接收
     *  - 其它人仅当 dataScope=team 且 teamId 等于 targetTeamId，或 dataScope=self 且 lineId 等于 targetLineId
     */
    public void broadcastScoped(Long targetTeamId, Long targetLineId, Object data) {
        var targets = sessions.values().stream().filter(s -> isInScope(s, targetTeamId, targetLineId))
                .collect(Collectors.toList());
        send(targets, data, "SCOPE(team=" + targetTeamId + ",line=" + targetLineId + ")");
    }

    private boolean isInScope(WebSocketSession s, Long targetTeamId, Long targetLineId) {
        Map<String, Object> a = s.getAttributes();
        Object role = a.get("roleCode");
        Object scope = a.get("dataScope");
        if ("SYS_ADMIN".equals(role)) return true;
        if ("all".equalsIgnoreCase(String.valueOf(scope))) return true;
        Object teamId = a.get("teamId");
        Object lineId = a.get("lineId");
        if ("team".equalsIgnoreCase(String.valueOf(scope)) && targetTeamId != null) {
            return Objects.equals(targetTeamId, teamId);
        }
        if ("self".equalsIgnoreCase(String.valueOf(scope)) && targetLineId != null) {
            return Objects.equals(targetLineId, lineId);
        }
        return false;
    }

    private void send(Iterable<WebSocketSession> targets, Object data, String tag) {
        TextMessage message;
        try {
            message = new TextMessage(objectMapper.writeValueAsString(data));
        } catch (Exception e) {
            log.error("Failed to serialize notify data, tag={}", tag, e);
            return;
        }
        int ok = 0, fail = 0;
        for (WebSocketSession s : targets) {
            if (!s.isOpen()) { fail++; continue; }
            try {
                s.sendMessage(message);
                ok++;
            } catch (Exception e) {
                fail++;
                log.warn("Failed to send notify to session {}", s.getId(), e);
            }
        }
        log.debug("Notify push tag={} ok={} fail={}", tag, ok, fail);
    }

    public int onlineCount() {
        return sessions.size();
    }
}
