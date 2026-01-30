package com.fds.core.domain.rule.service.executor;

import com.fds.core.domain.rule.entity.SqlFact;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.BeanPropertySqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SqlFactExecutor {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public boolean execute(SqlFact fact, TransactionEntity tx) {
        BeanPropertySqlParameterSource params = new BeanPropertySqlParameterSource(tx);
        try {
            Integer result = jdbcTemplate.queryForObject(fact.getSqlScript(), params, Integer.class);
            return result != null;
        } catch (Exception e) {
            return false;
        }
    }
}