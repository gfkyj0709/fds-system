package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "fds_action_code")
public class ActionCode {

    @Id
    @Column(length = 2) // "00", "99"
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type")
    private ActionType actionType; // ALLOW, BLOCK_ALL...

    private String description; // "정상 승인", "분실 도난 카드"
}