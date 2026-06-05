package com.mes.common.config.scheduler;

import com.mes.common.config.websocket.DashboardWebSocketHandler;
import com.mes.common.config.websocket.NotifyWebSocketHandler;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.service.ExceptionRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExceptionTimeoutScheduler {

    private final ExceptionRecordService exceptionRecordService;
    private final DashboardWebSocketHandler dashboardWebSocketHandler;
    private final NotifyWebSocketHandler notifyWebSocketHandler;

    /**
     * 每分钟检查一次超时异常
     * - 标记超时已通知
     * - V3.3 自动升级: L1 → L2 → L3 → L4(厂级)
     * - 推送超时告警和升级通知
     */
    @Scheduled(fixedRateString = "${mes.exception.timeout-check-interval:60000}")
    public void checkTimeoutExceptions() {
        try {
            List<ExceptionRecordEntity> timeoutRecords = exceptionRecordService.checkTimeouts(50);
            if (!timeoutRecords.isEmpty()) {
                log.warn("Found {} timeout exceptions", timeoutRecords.size());
                int escalatedCount = 0;
                for (ExceptionRecordEntity record : timeoutRecords) {
                    exceptionRecordService.markNotified(record.getId());
                    // V3.3 超时自动升级(单次升级避免雪崩,持续超时由下一次扫描再升)
                    try {
                        if (exceptionRecordService.escalateException(record.getId())) {
                            escalatedCount++;
                        }
                    } catch (Exception e) {
                        log.error("Failed to escalate exception: no={}", record.getExceptionNo(), e);
                    }
                }
                log.info("Auto-escalated {} of {} timeout exceptions", escalatedCount, timeoutRecords.size());
                // 推送到看板：用于自动刷新计数
                dashboardWebSocketHandler.broadcast(
                        Map.of("type", "EXCEPTION_TIMEOUT", "count", timeoutRecords.size(),
                                "escalatedCount", escalatedCount));
                // 推送到业务通知：触发前端铃铛 + Notification 弹窗
                Map<String, Object> payload = new HashMap<>();
                payload.put("type", "EXCEPTION_TIMEOUT");
                payload.put("count", timeoutRecords.size());
                payload.put("escalatedCount", escalatedCount);
                payload.put("timestamp", System.currentTimeMillis());
                notifyWebSocketHandler.broadcast(payload);
            }
        } catch (Exception e) {
            log.error("Exception timeout check failed", e);
        }
    }
}