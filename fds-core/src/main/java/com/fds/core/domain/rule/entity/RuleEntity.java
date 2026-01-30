package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "fds_rule")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RuleEntity {

    @Id
    @Column(name = "rule_code")
    private String ruleCode;

    @Column(nullable = false)
    private String ruleName;

    // 👇 [추가] 룰에 대한 친절한 설명 (예: "고액이면서 해외거래인 경우 차단")
    @Column(columnDefinition = "TEXT")
    private String description; 

    @Column(nullable = false, columnDefinition = "TEXT")
    private String expression; 

    @Column(nullable = false)
    private boolean isActive;

    @Column(nullable = false)
    private int priority;
}