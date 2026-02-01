package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.infrastructure.FactExecutor;
// import com.fds.core.domain.rule.repository.PayloadFactRepository; // 👈 혹시 Repository 이름이 다르면 맞춰주세요
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PayloadFactExecutor implements FactExecutor {

    // 만약 Fact 엔티티 안에 conditionScript가 바로 있다면 Repository는 필요 없을 수도 있습니다.
    // 하지만 구조상 PayloadFact를 따로 조회해야 한다면 유지합니다.
    // 여기서는 Fact 객체 자체가 PayloadFact로 캐스팅되어 들어온다고 가정하고 작성하겠습니다.

    @Override
    public Object execute(Fact fact, TransactionEntity tx) { // 👈 boolean -> Object 변경
        try {
            // 1. PayloadFact로 캐스팅 (Router에서 타입을 확인하고 보내줌)
            if (!(fact instanceof PayloadFact)) {
                log.warn("PayloadFactExecutor에 잘못된 타입이 전달됨: {}", fact.getClass().getSimpleName());
                return false;
            }
            PayloadFact payloadFact = (PayloadFact) fact;

            // 2. 실행할 스크립트 가져오기 (예: "amount >= 1000000" 또는 "amount")
            String script = payloadFact.getConditionScript();
            if (script == null || script.isBlank()) {
                return false;
            }

            // 3. SpEL(Spring Expression Language)로 실행
            ExpressionParser parser = new SpelExpressionParser();
            StandardEvaluationContext context = new StandardEvaluationContext(tx); // TransactionEntity를 변수로 사용

            // getValue()는 결과가 Boolean이면 true/false를, 숫자면 숫자를 리턴합니다 (Object)
            Object result = parser.parseExpression(script).getValue(context);
            
            log.debug("📝 [SpEL 실행] Script='{}' -> Result={}", script, result);
            return result;

        } catch (Exception e) {
            log.error("❌ SpEL 실행 오류 [Fact: {}]: {}", fact.getFactName(), e.getMessage());
            return false; // 오류 시 기본값 (False)
        }
    }
}