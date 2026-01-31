package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "fds_rule")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RuleEntity {

    @Id
    @Column(name = "rule_id")
    private String ruleId;

    @Column(nullable = false)
    private String ruleName;

    @Column(columnDefinition = "TEXT")
    private String description; 

    @Column(nullable = false, columnDefinition = "TEXT")
    private String expression; 

    @Column(nullable = false)
    private boolean isActive;

    @Column(nullable = false)
    private int priority;

    @Setter 
    @Transient
    private List<String> postfixExpression; 
}