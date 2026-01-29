package com.fds.core.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;      // 사용자 ID
    private Long amount;        // 거래 금액
    private String merchantId;  // 가맹점 ID
    private String status;      // 거래 상태 (PENDING, APPROVED, FRAUD)
    
    private LocalDateTime createdAt; // 거래 발생 시간

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) this.status = "PENDING";
    }
}