package com.mes.common.config.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final DashboardWebSocketHandler dashboardWebSocketHandler;
    private final NotifyWebSocketHandler notifyWebSocketHandler;
    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;

    public WebSocketConfig(DashboardWebSocketHandler dashboardWebSocketHandler,
                        NotifyWebSocketHandler notifyWebSocketHandler,
                        JwtHandshakeInterceptor jwtHandshakeInterceptor) {
        this.dashboardWebSocketHandler = dashboardWebSocketHandler;
        this.notifyWebSocketHandler = notifyWebSocketHandler;
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // B2: 握手时强制 JWT 鉴权（从 query ?token=xxx 读取），未携带/无效则 401 拒绝
        // B1: Notify 服务按 userId/roleCode/dataScope 定向推送
        registry.addHandler(notifyWebSocketHandler, "/ws/notify")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
        registry.addHandler(dashboardWebSocketHandler, "/ws/dashboard")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}