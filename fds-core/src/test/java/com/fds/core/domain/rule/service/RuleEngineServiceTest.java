package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.entity.SqlFact;
import com.fds.core.domain.rule.service.executor.FactExecutorRouter;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RuleEngineServiceTest {

    @Mock RuleManager ruleManager;
    @Mock FactExecutorRouter executorRouter;
    @InjectMocks RuleEngineService ruleEngineService;

    // 대량의 팩트를 담을 리스트
    private List<PayloadFact> payloadFacts = new ArrayList<>();
    private List<SqlFact> sqlFacts = new ArrayList<>();

    @BeforeEach
    void setUp() {
        payloadFacts.clear();
        sqlFacts.clear();

        // 1. Payload 팩트 20개 생성 (P_0 ~ P_19)
        for (int i = 0; i < 20; i++) {
            PayloadFact f = new PayloadFact();
            ReflectionTestUtils.setField(f, "factId", "P_" + i);
            payloadFacts.add(f);
        }

        // 2. SQL 팩트 40개 생성 (S_0 ~ S_39)
        for (int i = 0; i < 40; i++) {
            SqlFact f = new SqlFact();
            ReflectionTestUtils.setField(f, "factId", "S_" + i);
            sqlFacts.add(f);
        }
    }

    @Test
    @DisplayName("🔥 대규모 룰(60개) 검증: RuleManager 캐싱 구조 반영")
    void testMassiveRules() {
        TransactionEntity tx = TransactionEntity.builder().id(1L).build();

        // Mocking: 짝수 ID는 True, 홀수 ID는 False
        mockFactExecutionResults();

        // 팩트 단건 조회를 Mocking
        when(ruleManager.getFact(anyString())).thenAnswer(invocation -> {
            String code = invocation.getArgument(0);
            return findFactInList(code);
        });

        int passedCount = 0;

        // --- 1. 단순 Payload 룰 (20개) ---
        for (int i = 0; i < 20; i++) {
            boolean expected = (i % 2 == 0);
            String expression = "P_" + i;
            if (executeRule(expression, expected, tx)) passedCount++;
        }

        // --- 2. SQL 포함 복합 룰 (20개): P_i && S_i ---
        for (int i = 0; i < 20; i++) {
            boolean expected = (i % 2 == 0);
            String expression = "P_" + i + " && S_" + i;
            if (executeRule(expression, expected, tx)) passedCount++;
        }

        // --- 3. 괄호 포함 복잡 룰 (20개): (P_i || P_i+1) && S_i ---
        for (int i = 0; i < 20; i += 2) {
            String expression = String.format("( P_%d || P_%d ) && S_%d", i, i + 1, i);
            if (executeRule(expression, true, tx)) passedCount++;
        }

        System.out.println("✅ 총 60개 룰 시나리오 테스트 완료. 성공: " + passedCount);
        assertEquals(50, passedCount); // 단순 룰 20 + 복합 룰 20 + 괄호 룰 10 = 50
    }

    private Fact findFactInList(String code) {
        if (code.startsWith("P_")) {
            return payloadFacts.stream().filter(f -> f.getFactId().equals(code)).findFirst().orElse(null);
        } else {
            return sqlFacts.stream().filter(f -> f.getFactId().equals(code)).findFirst().orElse(null);
        }
    }

    private boolean executeRule(String expression, boolean expectedResult, TransactionEntity tx) {
        RuleEntity rule = RuleEntity.builder()
                .ruleId("RULE_GEN")
                .ruleName("Generated Rule")
                .expression(expression)
                .isActive(true)
                .priority(1)
                .build();

        // RuleManager가 해주는 파싱을 여기서 수동으로 주입 (Unit Test니까)
        // 운영 코드에서는 RuleManager.refreshRules()가 채운다.
        rule.setPostfixExpression(new ArrayList<>(com.fds.core.domain.rule.service.util.RuleParser.convertToPostfix(expression)));

        boolean actualResult = ruleEngineService.evaluate(rule, tx);
        return actualResult == expectedResult;
    }

    private void mockFactExecutionResults() {
        for (PayloadFact f : payloadFacts) {
            int id = Integer.parseInt(f.getFactId().split("_")[1]);
            lenient().when(executorRouter.execute(eq(f), any())).thenReturn(id % 2 == 0);
        }
        for (SqlFact f : sqlFacts) {
            int id = Integer.parseInt(f.getFactId().split("_")[1]);
            lenient().when(executorRouter.execute(eq(f), any())).thenReturn(id % 2 == 0);
        }
    }
}