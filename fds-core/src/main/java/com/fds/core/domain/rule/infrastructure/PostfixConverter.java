package com.fds.core.domain.rule.infrastructure;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class PostfixConverter {

    // 연산자 우선순위
    private static final Map<String, Integer> PRIORITY = Map.of(
            "&&", 1,
            "||", 1,
            "(", 0
    );

    public List<String> convertToPostfix(String infix) {
        List<String> postfix = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();

        // 공백 기준으로 토큰 분리 (예: "#F.0001 && #F.0002")
        String[] tokens = infix.split("\\s+");

        for (String token : tokens) {
            if (isOperator(token)) {
                while (!stack.isEmpty() && PRIORITY.getOrDefault(stack.peek(), 0) >= PRIORITY.get(token)) {
                    postfix.add(stack.pop());
                }
                stack.push(token);
            } else if ("(".equals(token)) {
                stack.push(token);
            } else if (")".equals(token)) {
                while (!stack.isEmpty() && !"(".equals(stack.peek())) {
                    postfix.add(stack.pop());
                }
                stack.pop(); // '(' 제거
            } else {
                // 피연산자 (Fact ID)
                postfix.add(token);
            }
        }

        while (!stack.isEmpty()) {
            postfix.add(stack.pop());
        }

        return postfix;
    }

    private boolean isOperator(String token) {
        return "&&".equals(token) || "||".equals(token);
    }
}