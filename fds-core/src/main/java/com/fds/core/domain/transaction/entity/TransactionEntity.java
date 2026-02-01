package com.fds.core.domain.transaction.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter // 👈 1. 이게 없어서 에러가 났습니다! (추가해주세요)
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "transaction_history")
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    private BigDecimal amount;

    private String merchantName;

    private String country;

    private String result; // PASS, BLOCK 등

    private LocalDateTime timestamp;
}