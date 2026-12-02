package com.fds.core.domain.rule.util;

import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class PostfixConverter {

    // 연산자 우선순위 정의 (높을수록 먼저 계산)
    private static final Map<String, Integer> precedence = new HashMap<>();

    static {
        precedence.put("||", 1);
        precedence.put("&&", 2);
        precedence.put("==", 3); precedence.put("!=", 3);
        precedence.put("<", 4);  precedence.put(">", 4);
        precedence.put("<=", 4); precedence.put(">=", 4);
        precedence.put("+", 5);  precedence.put("-", 5);
        precedence.put("*", 6);  precedence.put("/", 6);
    }

    /**
     * 중위 표기식 -> 후위 표기식 변환
     * 예: "A >= B" -> ["A", "B", ">="]
     */
    public List<String> convertToPostfix(String infixExpression) {
        List<String> output = new ArrayList<>();
        Stack<String> stack = new Stack<>();

        // 공백 기준으로 쪼갭니다 (주의: DB에 넣을 때 띄어쓰기 필수!)
        String[] tokens = infixExpression.trim().split("\\s+");

        for (String token : tokens) {
            // 1. 연산자인 경우
            if (precedence.containsKey(token)) {
                while (!stack.isEmpty() && !stack.peek().equals("(") &&
                        precedence.getOrDefault(stack.peek(), 0) >= precedence.get(token)) {
                    output.add(stack.pop());
                }
                stack.push(token);
            }
            // 2. 괄호 시작
            else if (token.equals("(")) {
                stack.push(token);
            }
            // 3. 괄호 끝
            else if (token.equals(")")) {
                while (!stack.isEmpty() && !stack.peek().equals("(")) {
                    output.add(stack.pop());
                }
                stack.pop(); // '(' 제거
            }
            // 4. 피연산자 (팩트ID, 숫자, 문자열 등)
            else {
                output.add(token);
            }
        }

        // 스택에 남은 연산자 모두 배출
        while (!stack.isEmpty()) {
            output.add(stack.pop());
        }

        return output;
    }
}