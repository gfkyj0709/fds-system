package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.service.executor.FactExecutorRouter;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RuleEngineService {

    private final RuleManager ruleManager;
    private final FactExecutorRouter factExecutor; // Router가 실행을 담당

    /**
     * 룰 하나를 평가하여 차단 여부(True/False)를 반환
     */
    public boolean evaluate(RuleEntity rule, TransactionEntity tx) {
        
        // 1. 이미 RuleManager에서 변환된 후위표기식을 가져옵니다.
        List<String> postfix = rule.getPostfixExpression();
        
        if (postfix == null || postfix.isEmpty()) {
            log.warn("⚠️ 룰[{}]의 수식이 비어있습니다. (PASS 처리)", rule.getRuleName());
            return false;
        }

        // 2. 스택 기반 연산 실행 (Boolean + Number 혼용을 위해 Object 사용)
        Deque<Object> stack = new ArrayDeque<>();

        try {
            for (String token : postfix) {
                if (isOperator(token)) {
                    // (1) 연산자 처리
                    if (stack.size() < 2) {
                        throw new IllegalStateException("연산자 '" + token + "'에 필요한 피연산자가 부족합니다.");
                    }
                    Object right = stack.pop(); // 스택은 LIFO (순서 중요!)
                    Object left = stack.pop();
                    
                    Object result = calculate(token, left, right);
                    stack.push(result);
                    
                } else {
                    // (2) 피연산자 처리 (팩트 ID 또는 상수 숫자)
                    Object value = resolveValue(token, tx);
                    stack.push(value);
                }
            }
        } catch (Exception e) {
            log.error("❌ 룰 실행 중 오류 발생 [Rule: {}]: {}", rule.getRuleName(), e.getMessage());
            return false; // 오류 시 안전하게 통과
        }

        // 3. 최종 결과 반환
        if (stack.isEmpty()) return false;
        
        Object finalResult = stack.pop();
        
        // 결과가 True면 차단(BLOCK)
        if (finalResult instanceof Boolean && (Boolean) finalResult) {
            log.warn("🛑 [BLOCK] 룰[{}] 조건 만족 -> 차단!", rule.getRuleName());
            return true;
        } else {
            log.debug("✅ [PASS] 룰[{}] 통과", rule.getRuleName());
            return false;
        }
    }

    // 토큰이 팩트 ID면 실행하고, 아니면 숫자로 변환
    private Object resolveValue(String token, TransactionEntity tx) {
        // 1. 팩트인지 확인 (#F.xxxx)
        Fact fact = ruleManager.getFact(token);
        
        if (fact != null) {
            // 팩트 실행 (DB 조회 or Redis 조회)
            Object result = factExecutor.execute(fact, tx);
            log.debug("🔍 팩트 조회: [{}] -> {}", fact.getFactName(), result);
            return result;
        } else {
            // 2. 팩트가 아니면 상수(숫자)로 취급 (예: "1000000", "5")
            try {
                return new BigDecimal(token);
            } catch (NumberFormatException e) {
                // 숫자가 아니면 문자열 그대로 반환 (나중에 문자열 비교 기능 확장 대비)
                return token;
            }
        }
    }

    private boolean isOperator(String token) {
        return List.of(">=", "<=", ">", "<", "==", "!=", "&&", "||").contains(token);
    }

    // 실제 연산 수행 (BigDecimal 활용)
    private Object calculate(String op, Object leftObj, Object rightObj) {
        
        // 1. 논리 연산 (AND, OR)
        if ("&&".equals(op) || "||".equals(op)) {
            boolean l = (Boolean) leftObj;
            boolean r = (Boolean) rightObj;
            return "&&".equals(op) ? (l && r) : (l || r);
        }

        // 2. 비교 연산 (숫자 비교) - 안전하게 BigDecimal로 변환하여 계산
        BigDecimal left = toBigDecimal(leftObj);
        BigDecimal right = toBigDecimal(rightObj);
        int compare = left.compareTo(right);

        return switch (op) {
            case ">=" -> compare >= 0;
            case "<=" -> compare <= 0;
            case ">"  -> compare > 0;
            case "<"  -> compare < 0;
            case "==" -> compare == 0;
            case "!=" -> compare != 0;
            default -> throw new IllegalArgumentException("지원하지 않는 연산자: " + op);
        };
    }

    // 숫자 변환 도우미 (Integer, Long, String 등을 BigDecimal로 통일)
    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return new BigDecimal(value.toString());
        if (value instanceof String) return new BigDecimal((String) value);
        throw new IllegalArgumentException("숫자로 변환할 수 없는 값입니다: " + value);
    }
}