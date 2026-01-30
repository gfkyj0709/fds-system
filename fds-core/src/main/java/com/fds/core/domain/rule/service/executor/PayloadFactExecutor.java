package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

@Component
public class PayloadFactExecutor {

    private final ExpressionParser parser = new SpelExpressionParser();

    public boolean execute(PayloadFact fact, TransactionEntity tx) {
        StandardEvaluationContext context = new StandardEvaluationContext(tx);
        try {
            return Boolean.TRUE.equals(
                parser.parseExpression(fact.getConditionScript()).getValue(context, Boolean.class)
            );
        } catch (Exception e) {
            return false;
        }
    }
}