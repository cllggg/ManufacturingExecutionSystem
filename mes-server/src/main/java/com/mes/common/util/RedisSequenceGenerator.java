package com.mes.common.util;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Redis-based sequence number generator for business codes.
 * Thread-safe, cluster-safe.
 *
 * Key format: seq:{prefix}:yyyyMMdd
 * TTL: 48 hours (auto-expire after 2 days of inactivity)
 */
@Component
@RequiredArgsConstructor
public class RedisSequenceGenerator {

    private final StringRedisTemplate redisTemplate;

    /**
     * Generate a business code with format: {prefix}{yyyyMMdd}{seq, zero-padded to width}
     *
     * @param prefix code prefix, e.g. "WO", "RP", "EX", "DF"
     * @param width  sequence number width (zero-padded), e.g. 4 → %04d
     * @return generated code, e.g. "WO202606040001"
     */
    public String generate(String prefix, int width) {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String redisKey = "seq:" + prefix + ":" + datePart;

        Long seq = redisTemplate.opsForValue().increment(redisKey);
        // Set TTL on first creation (when seq == 1)
        if (seq != null && seq == 1) {
            redisTemplate.expire(redisKey, 48, TimeUnit.HOURS);
        }

        String format = "%s%s%0" + width + "d";
        return String.format(format, prefix, datePart, seq);
    }
}