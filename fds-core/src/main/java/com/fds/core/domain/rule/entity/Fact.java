package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Inheritance(strategy = InheritanceType.JOINED) // 상속 관계 (PayloadFact 등)
@DiscriminatorColumn(name = "dtype")
@Table(name = "fds_fact")
public abstract class Fact {

    @Id
    @Column(name = "fact_id", length = 20) // 👈 String으로 변경, 이름 명시
    private String factId; // (기존 Long id -> String factId)

    @Column(name = "fact_name", unique = true)
    private String factName;

    private String description;

    @Column(name = "type")
    private String type;

    private boolean isActive;
}