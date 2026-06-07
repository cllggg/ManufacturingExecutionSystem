package com.mes.dashboard.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * V3.11 - 仪表板简单缓存门面
 *  - 用 Redis 做 TTL 缓存,减少 N+1 / 复杂统计查询
 *  - key 形如 dashboard:overview:{tenantId}:{userId}
 *  - 默认 TTL 30s,可由调用方覆盖
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DashboardCache {

    private final StringRedisTemplate redis;

    public String get(String key) {
        try {
            return redis.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("dashboard cache get failed, fall through. key={}, err={}", key, e.getMessage());
            return null;
        }
    }

    public void put(String key, String value, Duration ttl) {
        try {
            redis.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.warn("dashboard cache put failed, ignore. key={}, err={}", key, e.getMessage());
        }
    }

    public void evict(String key) {
        try {
            redis.delete(key);
        } catch (Exception e) {
            log.warn("dashboard cache evict failed. key={}, err={}", key, e.getMessage());
        }
    }

    public <T> T computeOrGet(String key, Duration ttl, Supplier<T> loader, com.fasterxml.jackson.databind.ObjectMapper mapper, Class<T> clazz) {
        String hit = get(key);
        if (hit != null) {
            try {
                return mapper.readValue(hit, clazz);
            } catch (Exception e) {
                log.warn("dashboard cache deserialize failed, re-compute. key={}", key);
            }
        }
        T v = loader.get();
        if (v != null) {
            try {
                put(key, mapper.writeValueAsString(v), ttl);
            } catch (Exception e) {
                log.warn("dashboard cache serialize failed. key={}", key);
            }
        }
        return v;
    }

    /**
     * 用于 List<T> 等带泛型的场景：用 TypeReference 保留元素类型，
     * 否则 Jackson 会把 JSON 数组反序列化成 List<LinkedHashMap>，后续用 getter 会 ClassCastException
     */
    public <T> T computeOrGet(String key, Duration ttl, Supplier<T> loader, com.fasterxml.jackson.databind.ObjectMapper mapper, com.fasterxml.jackson.core.type.TypeReference<T> typeRef) {
        String hit = get(key);
        if (hit != null) {
            try {
                return mapper.readValue(hit, typeRef);
            } catch (Exception e) {
                log.warn("dashboard cache deserialize failed, re-compute. key={}", key);
            }
        }
        T v = loader.get();
        if (v != null) {
            try {
                put(key, mapper.writeValueAsString(v), ttl);
            } catch (Exception e) {
                log.warn("dashboard cache serialize failed. key={}", key);
            }
        }
        return v;
    }
}
