package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.infrastructure.FactExecutor;
// import com.fds.core.domain.rule.infrastructure.PayloadFactExecutor;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Primary
@RequiredArgsConstructor
public class FactExecutorRouter implements FactExecutor {

    // 👇 두 녀석 다 주입받습니다.
    private final PayloadFactExecutor payloadExecutor;
    private final RedisFactExecutor redisExecutor;

    @Override
    public Object execute(Fact fact, TransactionEntity tx) { // 👈 boolean -> Object 변경 필수!
        
        // 1. Redis 타입인지 먼저 확인 (문자열 체크)
        if ("REDIS".equalsIgnoreCase(fact.getType())) {
            return redisExecutor.execute(fact, tx);
        }

        // 2. 기존 PayloadFact 클래스인지 확인
        if (fact instanceof PayloadFact pf) {
            return payloadExecutor.execute(pf, tx);
        }
        
        // (만약 Fact 엔티티 하나로 다 처리하는 구조라면 아래처럼 해도 됩니다)
        // if ("PAYLOAD".equalsIgnoreCase(fact.getType())) { ... }

        log.warn("⚠️ 처리할 수 없는 팩트 타입입니다: {} (Type: {})", 
                fact.getClass().getSimpleName(), fact.getType());
        return null;
    }
}