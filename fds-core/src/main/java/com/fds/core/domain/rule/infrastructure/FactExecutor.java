package com.fds.core.domain.rule.infrastructure;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.transaction.entity.TransactionEntity;

public interface FactExecutor {
    boolean execute(Fact fact, TransactionEntity tx);
}