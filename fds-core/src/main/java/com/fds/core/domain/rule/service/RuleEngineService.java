package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.service.executor.FactExecutorRouter;
import com.fds.core.domain.rule.service.util.RuleParser;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RuleEngineService {

    private final FactRepository factRepository;
    private final FactExecutorRouter executorRouter;

    @Transactional(readOnly = true)
    public boolean evaluate(RuleEntity rule, TransactionEntity tx) {
        // ⏱️ 시간 측정 시작
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        boolean result = false;
        try {
            // 1. 파싱 (Infix -> Postfix)
            Queue<String> postfixQueue = RuleParser.convertToPostfix(rule.getExpression());

            // 2. 팩트 조회
            Set<String> factIds = postfixQueue.stream()
                    .filter(token -> !isOperator(token))
                    .collect(Collectors.toSet());

            Map<String, Fact> factMap = factRepository.findAllById(factIds).stream()
                    .collect(Collectors.toMap(Fact::getFactCode, f -> f));

            // 3. 스택 연산 (Lazy Evaluation)
            Deque<Supplier<Boolean>> stack = new ArrayDeque<>();

            for (String token : postfixQueue) {
                if (isOperator(token)) {
                    processOperator(stack, token);
                } else {
                    Fact fact = factMap.get(token);
                    if (fact == null) {
                        log.error("❌ 팩트 미정의 오류: Rule={}, MissingFact={}", rule.getRuleName(), token);
                        return false;
                    }
                    stack.push(() -> executorRouter.execute(fact, tx));
                }
            }

            // 4. 최종 결과 실행
            result = !stack.isEmpty() && stack.pop().get();

        } catch (Exception e) {
            log.error("❌ 룰 실행 중 예외 발생: {}", rule.getRuleName(), e);
            result = false;
        } finally {
            // ⏱️ 시간 측정 종료 및 로그 출력
            stopWatch.stop();
            long time = stopWatch.getTotalTimeMillis();

            // ⭐ 요청하신 [상세 로그] 출력 (탐지된 경우 WARN, 아니면 INFO)
            if (result) {
                log.warn("🚨 [탐지성공] Rule='{}' | Time={}ms | Desc='{}' | Expr=[{}]", 
                        rule.getRuleName(), time, rule.getDescription(), rule.getExpression());
            } else {
                // 디버깅 레벨로 낮춰서 평소에는 너무 시끄럽지 않게 (필요시 INFO로 변경)
                log.info("✅ [탐지패스] Rule='{}' | Time={}ms | Desc='{}' | Expr=[{}]", 
                        rule.getRuleName(), time, rule.getDescription(), rule.getExpression());
            }
        }

        return result;
    }

    private void processOperator(Deque<Supplier<Boolean>> stack, String op) {
        Supplier<Boolean> right = stack.pop();
        Supplier<Boolean> left = stack.pop();

        if ("&&".equals(op) || "AND".equalsIgnoreCase(op)) {
            stack.push(() -> left.get() && right.get());
        } else if ("||".equals(op) || "OR".equalsIgnoreCase(op)) {
            stack.push(() -> left.get() || right.get());
        }
    }

    private boolean isOperator(String token) {
        return List.of("&&", "||", "AND", "OR").contains(token);
    }
}