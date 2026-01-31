package com.fds.core.domain.rule.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "fds_fact_payload")
@DiscriminatorValue("PAYLOAD")
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class FactPayload extends Fact {

    // 🚨 중요: 변수는 이거 하나여야 합니다! 
    // (혹시 condition_script 같은 다른 변수가 밑에 있다면 지워주세요)
    @Column(name = "condition_script", columnDefinition = "TEXT")
    private String conditionScript; 
}