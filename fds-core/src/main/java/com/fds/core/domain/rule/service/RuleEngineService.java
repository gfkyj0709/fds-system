package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.infrastructure.FactExecutor;
import com.fds.core.domain.rule.infrastructure.PostfixConverter;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RuleEngineService {

    private final RuleManager ruleManager;
    private final FactExecutor factExecutor;
    private final PostfixConverter postfixConverter;

    /**
     * 룰 하나를 평가하여 차단 여부(True/False)를 반환
     */
    public boolean evaluate(RuleEntity rule, TransactionEntity tx) {
        // 1. 후위표기식 변환 (최초 1회만 실행 후 캐싱됨)
        // 예: "#F.0001 && #F.0002" -> ["#F.0001", "#F.0002", "&&"]
        List<String> postfix = rule.getPostfixExpression();
        if (postfix == null || postfix.isEmpty()) {
            log.info("⚙️ 룰[{}] 파싱 시작: Expression='{}'", rule.getRuleName(), rule.getExpression());
            try {
                postfix = postfixConverter.convertToPostfix(rule.getExpression());
                rule.setPostfixExpression(postfix);
            } catch (Exception e) {
                log.error("❌ 룰 파싱 실패: {}", rule.getRuleName(), e);
                return false; // 파싱 실패 시 안전하게 통과(False) 처리
            }
        }

        // 2. 스택 기반 연산 실행
        Deque<Boolean> stack = new ArrayDeque<>();

        for (String token : postfix) {
            if (isOperator(token)) {
                // 연산자(AND, OR)일 경우 스택에서 결과 두 개를 꺼내 계산
                if (stack.size() < 2) {
                    log.error("❌ 수식 오류: 연산자 '{}'에 필요한 피연산자가 부족합니다.", token);
                    return false;
                }
                boolean b2 = stack.pop(); // 스택은 LIFO이므로 순서 주의
                boolean b1 = stack.pop();
                boolean result = calculate(token, b1, b2);
                stack.push(result);
            } else {
                // 피연산자(Fact ID)일 경우 -> 팩트 실행
                Fact fact = ruleManager.getFact(token);
                
                if (fact == null) {
                    // 🚨 가장 의심되는 부분: 여기서 로그가 찍히는지 확인하세요!
                    log.error("🚨 치명적 오류: 룰에 정의된 팩트 ID[{}]를 RuleManager에서 찾을 수 없습니다. (오타 확인 필요)", token);
                    return false; // 팩트를 못 찾으면 룰 실행 불가 -> 통과 처리
                }

                // 팩트 실행 (FactExecutor 위임)
                boolean result = factExecutor.execute(fact, tx);
                
                // 🔍 디버깅용 로그: 각 팩트의 결과가 무엇인지 출력
                log.info("   👉 팩트검사[{}] ({}) -> 결과: {}", token, fact.getFactName(), result);
                
                stack.push(result);
            }
        }

        // 3. 최종 결과 반환
        if (stack.isEmpty()) {
            log.error("❌ 룰 실행 오류: 스택이 비어있습니다.");
            return false;
        }

        boolean finalResult = stack.pop();
        if (finalResult) {
            log.warn("🛑 [BLOCK] 룰[{}]에 의해 차단됨!", rule.getRuleName());
        } else {
            log.debug("✅ [PASS] 룰[{}] 통과", rule.getRuleName());
        }

        return finalResult;
    }

    // 연산자 판별
    private boolean isOperator(String token) {
        return "&&".equals(token) || "||".equals(token);
    }

    // 논리 연산 수행
    private boolean calculate(String operator, boolean b1, boolean b2) {
        switch (operator) {
            case "&&": return b1 && b2; // AND
            case "||": return b1 || b2; // OR
            default: throw new IllegalArgumentException("지원하지 않는 연산자: " + operator);
        }
    }
}