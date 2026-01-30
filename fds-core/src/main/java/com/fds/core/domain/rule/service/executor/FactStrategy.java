package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.transaction.entity.TransactionEntity;

/**
 * JAR(Bean) 타입의 팩트가 구현해야 하는 전략 인터페이스
 * 복잡한 Java 로직, 외부 API 호출, 복합 SQL 연산 등을 수행함
 */
public interface FactStrategy {
    
    /**
     * 팩트 비즈니스 로직 수행
     * @param tx 거래 전문 데이터 (필요 시 필드 접근)
     * @return 팩트 충족 여부 (True/False)
     */
    boolean check(TransactionEntity tx);
}