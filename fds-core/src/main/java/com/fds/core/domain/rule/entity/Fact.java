package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "fds_fact")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "dtype")
@Getter
@SuperBuilder
@NoArgsConstructor
public abstract class Fact {

    @Id
    @Column(name = "fact_id")
    private String factId;

    @Column(nullable = false)
    private String factName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "dtype", insertable = false, updatable = false)
    private String factType;
}