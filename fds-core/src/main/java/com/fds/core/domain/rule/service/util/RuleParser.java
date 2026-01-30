package com.fds.core.domain.rule.service.util;

import java.util.*;

public class RuleParser {

    // 연산자 우선순위
    private static final Map<String, Integer> PRECEDENCE = Map.of(
        "||", 1, "OR", 1,
        "&&", 2, "AND", 2,
        "(", 0
    );

    /**
     * 입력: "F.0001 && ( F.0002 || F.0003 )"
     * 출력: ["F.0001", "F.0002", "F.0003", "||", "&&"] (Queue 형태)
     */
    public static Queue<String> convertToPostfix(String expression) {
        Queue<String> outputQueue = new ArrayDeque<>();
        Deque<String> operatorStack = new ArrayDeque<>();

        // 토큰 분리 (공백, 괄호 처리 포함)
        String cleaned = expression.replace("(", " ( ").replace(")", " ) ");
        String[] tokens = cleaned.trim().split("\\s+");

        for (String token : tokens) {
            if (isFactCode(token)) {
                outputQueue.add(token); // 피연산자(Fact)는 바로 출력
            } else if ("(".equals(token)) {
                operatorStack.push(token);
            } else if (")".equals(token)) {
                while (!operatorStack.isEmpty() && !"(".equals(operatorStack.peek())) {
                    outputQueue.add(operatorStack.pop());
                }
                operatorStack.pop(); // '(' 제거
            } else if (isOperator(token)) {
                while (!operatorStack.isEmpty() && 
                       PRECEDENCE.getOrDefault(token, 0) <= PRECEDENCE.getOrDefault(operatorStack.peek(), 0)) {
                    outputQueue.add(operatorStack.pop());
                }
                operatorStack.push(token);
            }
        }

        while (!operatorStack.isEmpty()) {
            outputQueue.add(operatorStack.pop());
        }

        return outputQueue;
    }

    private static boolean isOperator(String token) {
        return PRECEDENCE.containsKey(token) && !"(".equals(token);
    }
    
    // F.으로 시작하거나 M. S. 등으로 시작하는 코드 패턴 확인
    private static boolean isFactCode(String token) {
        return !isOperator(token) && !"(".equals(token) && !")".equals(token);
    }
}