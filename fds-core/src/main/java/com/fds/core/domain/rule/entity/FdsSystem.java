package com.fds.core.domain.rule.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "fds_system")
public class FdsSystem {

    @Id
    @Column(name = "system_id", length = 20)
    private String systemId; // "SYS_PAY", "SYS_LOGIN"

    @Column(name = "system_name")
    private String systemName; // "결제 시스템", "로그인 시스템"
}