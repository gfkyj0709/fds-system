package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.SqlFact;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FactExecutorRouter {

    private final PayloadFactExecutor payloadExecutor;
    private final SqlFactExecutor sqlExecutor;

    public boolean execute(Fact fact, TransactionEntity tx) {
        // Java 17+ Switch Expression
        return switch (fact) {
            case PayloadFact pf -> payloadExecutor.execute(pf, tx);
            case SqlFact sf -> sqlExecutor.execute(sf, tx);
            default -> throw new IllegalArgumentException("지원하지 않는 팩트 타입");
        };
    }
}