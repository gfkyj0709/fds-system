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
    private String ruleId; // #R.0001

    @Column(name = "rule_name")
    private String ruleName;

    private String description;

    @Column(name = "expression", columnDefinition = "TEXT")
    private String expression; // #F.0001 >= 1000000

    @Column(name = "is_active")
    private boolean isActive;

    @Column(name = "priority")
    private int priority;

    // 👇 [New] 룰 그룹 연결 (어떤 그룹 소속인가?)
    @ManyToOne(fetch = FetchType.EAGER) // 편의상 EAGER (캐싱할 때 데이터 다 가져오기 위해)
    @JoinColumn(name = "group_id")
    private RuleGroup ruleGroup;

    // 👇 [New] 액션 코드 연결 (걸리면 어떻게 할 것인가?)
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "action_code")
    private ActionCode actionCode;

    // 후위표기식 (DB 저장 안 함)
    @Transient
    private List<String> postfixExpression;
}