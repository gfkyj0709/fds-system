package com.fds.core.domain.rule.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    // 키 만료 시간 (1분)
    private static final long DURATION_SECONDS = 60;

    /**
     * 유저의 결제 횟수를 1 증가시키고, 현재 횟수를 반환합니다.
     * @param userId 유저 ID
     * @return 현재까지의 결제 횟수
     */
    public long incrementTransactionCount(String userId) {
        String key = "user:" + userId + ":count";
        
        // 1. 카운트 증가 (없으면 0 -> 1로 생성됨)
        Long count = redisTemplate.opsForValue().increment(key);

        // 2. 처음 생성된 키라면(count가 1), 만료 시간(1분) 설정
        if (count != null && count == 1) {
            redisTemplate.expire(key, Duration.ofSeconds(DURATION_SECONDS));
        }

        log.info("🚀 [Redis] User={} / 1분 내 요청 횟수: {}", userId, count);
        return count != null ? count : 0;
    }
    
    /**
     * 현재 카운트 조회 (룰 엔진에서 사용)
     */
    public long getTransactionCount(String userId) {
        String key = "user:" + userId + ":count";
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0;
    }
}