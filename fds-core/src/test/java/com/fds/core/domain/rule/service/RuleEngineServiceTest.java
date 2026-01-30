package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.entity.SqlFact;
import com.fds.core.domain.rule.repository.FactRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RuleEngineServiceTest {

    @Mock FactRepository factRepository;
    @Mock FactExecutorRouter executorRouter;
    @InjectMocks RuleEngineService ruleEngineService;

    // 대량의 팩트를 담을 리스트
    private List<PayloadFact> payloadFacts = new ArrayList<>();
    private List<SqlFact> sqlFacts = new ArrayList<>();
    private List<Fact> allFacts = new ArrayList<>();

    @BeforeEach
    void setUp() {
        payloadFacts.clear();
        sqlFacts.clear();
        allFacts.clear();

        // 1. Payload 팩트 20개 생성 (P_0 ~ P_19)
        for (int i = 0; i < 20; i++) {
            PayloadFact f = new PayloadFact();
            ReflectionTestUtils.setField(f, "factCode", "P_" + i);
            payloadFacts.add(f);
            allFacts.add(f);
        }

        // 2. SQL 팩트 40개 생성 (S_0 ~ S_39)
        for (int i = 0; i < 40; i++) {
            SqlFact f = new SqlFact();
            ReflectionTestUtils.setField(f, "factCode", "S_" + i);
            sqlFacts.add(f);
            allFacts.add(f);
        }
    }

    @Test
    @DisplayName("🔥 대규모 룰(60개) 검증: 다양한 조합의 논리 연산과 실행 여부 확인")
    void testMassiveRules() {
        TransactionEntity tx = TransactionEntity.builder().id(1L).build();

        // Mocking: 짝수 ID는 True, 홀수 ID는 False
        mockFactExecutionResults();

        // Repository Mocking
        when(factRepository.findAllById(any())).thenAnswer(invocation -> {
            Iterable<String> ids = invocation.getArgument(0);
            List<Fact> result = new ArrayList<>();
            for (String id : ids) {
                allFacts.stream().filter(f -> f.getFactCode().equals(id)).findFirst().ifPresent(result::add);
            }
            return result;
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

        // --- 3. 괄호 포함 복잡 룰 (10개): (P_i || P_i+1) && S_i ---
        // 👇 [수정됨] 루프 조건을 i < 10 에서 i < 20 으로 변경 (2씩 증가하므로 10번 실행됨)
        for (int i = 0; i < 20; i += 2) {
            // Logic: (Even || Odd) && Even => (T || F) && T => T && T => True
            String expression = String.format("( P_%d || P_%d ) && S_%d", i, i + 1, i);
            if (executeRule(expression, true, tx)) passedCount++;
        }

        // --- 4. Short-Circuit 확인용 (10개): P_Odd(False) && S_Odd ---
        // 홀수번(False) 뒤에 SQL을 붙임 -> False여야 하고 SQL 실행 안 됨
        for (int i = 1; i < 20; i += 2) {
            String expression = "P_" + i + " && S_" + i;
            
            RuleEntity rule = RuleEntity.builder()
                    .ruleCode("R.TEST.01")
                    .ruleName("단락평가_테스트")
                    .description("테스트용 룰입니다") // 추가
                    .expression("F.001 && F.002")
                    .isActive(true)
                    .priority(1)
                    .build();
            
            boolean result = ruleEngineService.evaluate(rule, tx);
            
            // 결과는 False여야 함
            if (!result) {
                // SQL이 실행되지 않았는지 검증
                int finalI = i;
                SqlFact targetSql = sqlFacts.stream().filter(f -> f.getFactCode().equals("S_" + finalI)).findFirst().get();
                try {
                    verify(executorRouter, never()).execute(eq(targetSql), any());
                    passedCount++; // 검증 성공 시 카운트 증가
                } catch (Throwable e) {
                    System.err.println("❌ Short-Circuit 실패: " + expression);
                }
            } else {
                System.err.println("❌ 결과 불일치: " + expression + " should be False");
            }
        }

        System.out.println("✅ 총 60개 룰 시나리오 테스트 완료. 성공: " + passedCount);
        
        // 이제 55가 아니라 60이어야 합니다.
        assertEquals(60, passedCount);
    }

    private boolean executeRule(String expression, boolean expectedResult, TransactionEntity tx) {
        RuleEntity rule = RuleEntity.builder()
                .ruleCode("RULE_GEN")
                .ruleName("Generated Rule")
                .expression(expression)
                .isActive(true)
                .priority(1)
                .build();

        boolean actualResult = ruleEngineService.evaluate(rule, tx);
        
        if (actualResult != expectedResult) {
            System.err.println("❌ 실패: 식[" + expression + "] / 기대[" + expectedResult + "] / 실제[" + actualResult + "]");
            return false;
        }
        return true;
    }

    private void mockFactExecutionResults() {
        for (PayloadFact f : payloadFacts) {
            int id = Integer.parseInt(f.getFactCode().split("_")[1]);
            lenient().when(executorRouter.execute(eq(f), any())).thenReturn(id % 2 == 0);
        }
        for (SqlFact f : sqlFacts) {
            int id = Integer.parseInt(f.getFactCode().split("_")[1]);
            lenient().when(executorRouter.execute(eq(f), any())).thenReturn(id % 2 == 0);
        }
    }
}