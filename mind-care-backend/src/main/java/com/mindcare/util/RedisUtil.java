package com.mindcare.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Redis 通用缓存封装：资讯、量表、权限集合等热点数据统一走这里。
 * Redis 不可用时自动降级为「缓存未命中」，业务继续查库，避免缓存故障拖垮主流程；
 * 30 秒冷却后自动重试连接。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtil {
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private volatile long lastFailure = 0;
    private static final long COOLDOWN_MS = 30_000L;

    private boolean skipped() {
        return System.currentTimeMillis() - lastFailure < COOLDOWN_MS;
    }

    private void markFailure(String op, Exception e) {
        lastFailure = System.currentTimeMillis();
        log.warn("Redis {} 失败，缓存降级为回源数据库: {}", op, e.getMessage());
    }

    public void set(String key, Object value, Duration ttl) {
        if (skipped()) return;
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            markFailure("set", e);
        }
    }

    public void set(String key, Object value) {
        if (skipped()) return;
        try {
            redisTemplate.opsForValue().set(key, value);
        } catch (Exception e) {
            markFailure("set", e);
        }
    }

    public <T> T get(String key, Class<T> type) {
        if (skipped()) return null;
        try {
            Object raw = redisTemplate.opsForValue().get(key);
            return raw == null ? null : objectMapper.convertValue(raw, type);
        } catch (Exception e) {
            markFailure("get", e);
            return null;
        }
    }

    public <T> T get(String key, TypeReference<T> typeRef) {
        if (skipped()) return null;
        try {
            Object raw = redisTemplate.opsForValue().get(key);
            return raw == null ? null : objectMapper.convertValue(raw, typeRef);
        } catch (Exception e) {
            markFailure("get", e);
            return null;
        }
    }

    public <T> List<T> getList(String key, Class<T> type) {
        if (skipped()) return Collections.emptyList();
        try {
            Object raw = redisTemplate.opsForValue().get(key);
            return raw == null ? Collections.emptyList()
                    : objectMapper.convertValue(raw, new TypeReference<List<T>>() {});
        } catch (Exception e) {
            markFailure("getList", e);
            return Collections.emptyList();
        }
    }

    public Long increment(String key, long delta) {
        if (skipped()) return null;
        try {
            return redisTemplate.opsForValue().increment(key, delta);
        } catch (Exception e) {
            markFailure("increment", e);
            return null;
        }
    }

    public void delete(String key) {
        if (skipped()) return;
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            markFailure("delete", e);
        }
    }

    public void deleteByPattern(String pattern) {
        if (skipped()) return;
        try {
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            markFailure("deleteByPattern", e);
        }
    }

    public boolean exists(String key) {
        if (skipped()) return false;
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            markFailure("exists", e);
            return false;
        }
    }

    public static final class Keys {
        public static final String ARTICLE_LIST = "mindcare:article:list:";
        public static final String ARTICLE_DETAIL = "mindcare:article:detail:";
        public static final String SCALE = "mindcare:scale:";
        public static final String SCALE_QUESTIONS = "mindcare:scale:questions:";
        public static final String PERMISSION = "mindcare:perm:";
        public static final String SCHEDULE = "mindcare:schedule:";

        private Keys() {}
    }
}
