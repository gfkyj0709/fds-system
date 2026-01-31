package com.fds.core.domain.rule.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private final RedisTemplate<String, Object> redisTemplate;

    // ✅ 영진님의 전략: 고객|상점|카드 복합 키 생성
    private String generateKey(String customerNo, String merchant, String cardNo) {
        // 가독성을 위해 '|' 대신 Redis 표준인 ':'를 추천하지만, 원하시면 '|'로 하셔도 됩니다.
        // 여기선 표준인 : 사용 (예: FDS:STATS:1001:STARBUCKS:1234)
        return String.format("FDS:STATS:%s:%s:%s", customerNo, merchant, cardNo);
    }

    /**
     * 실시간 거래 발생 시: 누적 금액/횟수 증가 (INCR)
     * DB 조회 없이 Redis에서 바로 +연산 하므로 속도가 0.001초급
     */
    public void incrementTransactionStats(String customerNo, String merchant, String cardNo, long amount) {
        String key = generateKey(customerNo, merchant, cardNo);
        
        // 1. 누적 거래 횟수 + 1
        redisTemplate.opsForHash().increment(key, "accCount", 1);
        
        // 2. 누적 거래 금액 + amount
        redisTemplate.opsForHash().increment(key, "accAmount", amount);
        
        // 3. 마지막 거래일 갱신 (배치에서 활성 유저 판단용)
        redisTemplate.opsForHash().put(key, "lastTxDate", String.valueOf(System.currentTimeMillis()));

        // 4. 만료 시간 연장 (예: 3개월간 거래 없으면 자동 삭제)
        redisTemplate.expire(key, Duration.ofDays(90));
    }

    /**
     * 4시 배치용: 데이터 적재 (활성 유저는 건너뛰기)
     */
    public void loadBatchData(String customerNo, String merchant, String cardNo, Map<String, Object> dbData) {
        String key = generateKey(customerNo, merchant, cardNo);

        // ✅ 핵심 전략: 이미 키가 존재하면(활성 유저), DB 데이터로 덮어쓰지 않고 스킵!
        // (Redis가 더 최신 데이터일 수 있으므로)
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            log.debug("이미 활성화된 유저 데이터입니다. 업데이트 스킵 (Key: {})", key);
            return;
        }

        // 키가 없으면(휴면 or 신규), DB 데이터 적재
        redisTemplate.opsForHash().putAll(key, dbData);
        redisTemplate.expire(key, Duration.ofDays(90)); // TTL 설정
        log.info("배치 데이터 적재 완료 (Key: {})", key);
    }

    /**
     * 룰 엔진용: 특정 필드값 조회 (예: 누적 금액 얼마야?)
     */
    public long getAccumulatedAmount(String customerNo, String merchant, String cardNo) {
        String key = generateKey(customerNo, merchant, cardNo);
        Object value = redisTemplate.opsForHash().get(key, "accAmount");
        return value != null ? Long.parseLong(value.toString()) : 0L;
    }
}