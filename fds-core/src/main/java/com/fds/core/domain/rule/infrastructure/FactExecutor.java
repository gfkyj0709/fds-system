package com.fds.core.domain.rule.infrastructure;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.transaction.entity.TransactionEntity;

public interface FactExecutor {
    // 👇 여기를 boolean -> Object 로 바꿔주세요!
    Object execute(Fact fact, TransactionEntity tx);
    
    // supports 메소드가 있다면 그대로 두셔도 됩니다.
    default boolean supports(Fact fact) {
        return false;
    }
}