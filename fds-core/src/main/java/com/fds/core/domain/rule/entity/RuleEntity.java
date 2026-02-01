package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "fds_rule")
public class RuleEntity {

    @Id
    @Column(name = "rule_id", length = 50)
    private String ruleId;

    @Column(name = "rule_name")
    private String ruleName;

    private String description;

    @Column(name = "expression", columnDefinition = "TEXT")
    private String expression;

    @Column(name = "is_active")
    private boolean isActive;

    // 👇 이 필드가 없어서 에러가 났습니다! 꼭 넣어주세요.
    @Column(name = "priority")
    private int priority; 

    @Transient
    private List<String> postfixExpression;

    public void setPostfixExpression(List<String> postfixExpression) {
        this.postfixExpression = postfixExpression;
    }

    public List<String> getPostfixExpression() {
        return this.postfixExpression;
    }
}