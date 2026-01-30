package com.fds.core.domain.transaction.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties; // 추가
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "fds_transaction")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@JsonIgnoreProperties(ignoreUnknown = true) // ⭐ 추가: 모르는 필드 있어도 에러 안 나게 처리
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private String userId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(length = 10)
    private String country;

    @Column(length = 20)
    private String merchantName;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}