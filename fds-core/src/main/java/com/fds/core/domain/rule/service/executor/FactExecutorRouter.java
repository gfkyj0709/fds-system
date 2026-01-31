package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact; // 👈 이름 변경 (FactPayload -> PayloadFact)
import com.fds.core.domain.rule.infrastructure.FactExecutor;
import com.fds.core.domain.rule.infrastructure.PayloadFactExecutor;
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

    private final PayloadFactExecutor payloadExecutor;

    @Override
    public boolean execute(Fact fact, TransactionEntity tx) {
        
        // 로그를 보니 실행 객체가 'PayloadFact'입니다. 여기에 맞춰줍니다.
        return switch (fact) {
            case PayloadFact pf -> payloadExecutor.execute(pf, tx); // 👈 케이스 수정
            
            // case SqlFact sf -> sqlExecutor.execute(sf, tx); // (나중에 추가)
            
            default -> {
                log.warn("⚠️ 처리할 수 없는 팩트 타입입니다: {}", fact.getClass().getSimpleName());
                yield false;
            }
        };
    }
}