package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "fds_fact_payload")
@DiscriminatorValue("PAYLOAD")
@Getter
@NoArgsConstructor
public class PayloadFact extends Fact {

    // 예: "price >= 1000 && age in {10, 11, 12} && sex == 'male'"
    // SpEL은 'in' 연산자를 컬렉션 문법 {} 으로 처리 가능합니다.
    @Column(name = "condition_script", nullable = false, columnDefinition = "TEXT")
    private String conditionScript; 
}