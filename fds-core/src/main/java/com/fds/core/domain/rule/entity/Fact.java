package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "fds_fact")
@Inheritance(strategy = InheritanceType.JOINED) // 핵심: 조인 전략 사용
@DiscriminatorColumn(name = "fact_type") // 구분 컬럼 (SQL, PAYLOAD)
@Getter
@NoArgsConstructor
public abstract class Fact {

    @Id
    @Column(name = "fact_code")
    private String factCode; // 예: F.0001

    @Column(name = "fact_name")
    private String factName; // 관리용 이름
}