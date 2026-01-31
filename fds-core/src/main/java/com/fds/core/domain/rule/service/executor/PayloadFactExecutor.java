package com.fds.core.domain.rule.infrastructure;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.FactPayload;
import com.fds.core.domain.rule.repository.FactPayloadRepository;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PayloadFactExecutor implements FactExecutor {

    private final FactPayloadRepository factPayloadRepository;
    private final ExpressionParser parser = new SpelExpressionParser();

    @Override
    public boolean execute(Fact fact, TransactionEntity tx) {
        // 1. 팩트의 상세 조건(Script) 조회 (DB or Cache)
        // 성능을 위해선 캐싱이 필요하지만 일단 DB 조회
        FactPayload payload = factPayloadRepository.findById(fact.getFactId())
                .orElseThrow(() -> new IllegalArgumentException("Fact Payload not found: " + fact.getFactId()));

        String script = payload.getConditionScript(); // 예: "amount >= 1000000"

        // 2. SpEL 컨텍스트 설정 (TransactionEntity의 필드를 변수처럼 사용)
        StandardEvaluationContext context = new StandardEvaluationContext(tx);
        context.addPropertyAccessor(new MapAccessor()); // Map 접근 지원 (확장성)

        try {
            // 3. 실행 및 결과 반환
            Expression exp = parser.parseExpression(script);
            return Boolean.TRUE.equals(exp.getValue(context, Boolean.class));
        } catch (Exception e) {
            log.error("❌ SpEL 실행 오류 [Fact: {}]: Script='{}', Error={}", fact.getFactName(), script, e.getMessage());
            return false; // 에러 시 안전하게 False 반환
        }
    }
}