package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "fds_fact_sql")
@DiscriminatorValue("SQL")
@Getter
@NoArgsConstructor
public class SqlFact extends Fact {

    // 부모의 fact_code를 PK이자 FK로 사용함

    @Column(name = "sql_script", nullable = false, columnDefinition = "TEXT")
    private String sqlScript; // 예: SELECT count(1) FROM ...
}