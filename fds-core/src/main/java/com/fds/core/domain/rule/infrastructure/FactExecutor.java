package com.fds.core.domain.rule.infrastructure;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.transaction.entity.TransactionEntity;

/**
 * 팩트 실행기. 팩트 종류(Payload / Redis / SQL)마다 하나씩 구현한다.
 *
 * <p>반환값은 룰 수식의 비교 연산에 그대로 쓰이는 값이다. 숫자 팩트는
 * {@code BigDecimal}/{@code Long}, 조건 판정 팩트는 {@code Boolean}을 돌려준다.
 */
public interface FactExecutor {

    /**
     * 팩트 값을 계산한다.
     *
     * @param fact 팩트 정의
     * @param tx   판정 대상 거래
     * @return 팩트 값 (숫자 또는 Boolean)
     */
    Object execute(Fact fact, TransactionEntity tx);

    /** 이 실행기가 해당 팩트를 처리할 수 있는지 여부. */
    default boolean supports(Fact fact) {
        return false;
    }
}