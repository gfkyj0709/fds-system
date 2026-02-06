package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "fds_rule_group")
public class RuleGroup {

    @Id
    @Column(name = "group_id", length = 20)
    private String groupId; // "GRP_AMT", "GRP_VELOCITY"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "system_id")
    private FdsSystem fdsSystem; // 부모 시스템

    @Column(name = "group_name")
    private String groupName; // "고액 체크 그룹"
}