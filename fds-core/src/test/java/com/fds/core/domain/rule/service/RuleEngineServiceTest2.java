package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.entity.SqlFact;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.service.executor.FactExecutorRouter;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RuleEngineServiceTest2 {

    @Mock FactRepository factRepository;
    @Mock FactExecutorRouter executorRouter;
    @InjectMocks RuleEngineService ruleEngineService;

    @Test
    @DisplayName("Short-Circuit 검증: 앞선 조건이 False면 뒤의 Fact(DB조회 등)는 실행되지 않아야 한다.")
    void testShortCircuit() {
        // Given
        // Builder 패턴으로 수정
        RuleEntity rule = RuleEntity.builder()
                .ruleCode("R.TEST.01")
                .ruleName("단락평가_테스트")
                .expression("F.001 && F.002")
                .isActive(true)
                .priority(1)
                .build();

        PayloadFact fact1 = createPayloadFact("F.001");
        SqlFact fact2 = createSqlFact("F.002");

        TransactionEntity tx = TransactionEntity.builder()
                .id(1L)
                .userId("user_test")
                .amount(BigDecimal.valueOf(50000))
                .country("KR")
                .build();

        when(factRepository.findAllById(any())).thenReturn(List.of(fact1, fact2));
        when(executorRouter.execute(eq(fact1), any())).thenReturn(false); // 첫 번째가 False

        // When
        boolean result = ruleEngineService.evaluate(rule, tx);

        // Then
        assertFalse(result);
        verify(executorRouter, times(1)).execute(eq(fact1), any());
        verify(executorRouter, never()).execute(eq(fact2), any()); // 두 번째는 실행 안 됨
    }

    @Test
    @DisplayName("복합 연산 검증: (F.001 || F.002) && F.003")
    void testComplexExpression() {
        // Given
        RuleEntity rule = RuleEntity.builder()
                .ruleCode("R.TEST.02")
                .expression("( F.001 || F.002 ) && F.003")
                .isActive(true)
                .build();

        PayloadFact f1 = createPayloadFact("F.001");
        SqlFact f2 = createSqlFact("F.002");
        PayloadFact f3 = createPayloadFact("F.003");
        
        TransactionEntity tx = TransactionEntity.builder().build();

        when(factRepository.findAllById(any())).thenReturn(List.of(f1, f2, f3));
        
        when(executorRouter.execute(eq(f1), any())).thenReturn(true);
        when(executorRouter.execute(eq(f3), any())).thenReturn(true);

        // When
        boolean result = ruleEngineService.evaluate(rule, tx);

        // Then
        assertTrue(result);
        verify(executorRouter, times(1)).execute(eq(f1), any());
        verify(executorRouter, never()).execute(eq(f2), any());
        verify(executorRouter, times(1)).execute(eq(f3), any());
    }

    private PayloadFact createPayloadFact(String code) {
        PayloadFact f = new PayloadFact();
        ReflectionTestUtils.setField(f, "factCode", code);
        return f;
    }

    private SqlFact createSqlFact(String code) {
        SqlFact f = new SqlFact();
        ReflectionTestUtils.setField(f, "factCode", code);
        return f;
    }
}