package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.service.RedisService;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import com.fds.core.domain.rule.infrastructure.FactExecutor; 

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisFactExecutor implements FactExecutor {

    private final RedisService redisService;

    @Override
    public boolean supports(Fact fact) {
        // DB에 팩트 타입을 'REDIS'라고 저장할 예정입니다.
        return "REDIS".equalsIgnoreCase(fact.getType());
    }

    @Override
    public Object execute(Fact fact, TransactionEntity tx) {
        // 1. Redis에서 현재 유저의 거래 횟수 조회
        long count = redisService.getTransactionCount(tx.getUserId());
        
        // 2. 로그로 확인
        log.debug("🏃 [RedisFact] 유저({})의 최근 1분 거래 횟수: {}", tx.getUserId(), count);
        
        // 3. 횟수 리턴 (룰 엔진이 이걸 가지고 '5 >= 5' 같은지 비교함)
        return count;
    }
}