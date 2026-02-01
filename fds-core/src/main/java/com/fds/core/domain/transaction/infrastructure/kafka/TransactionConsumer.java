package com.fds.core.domain.transaction.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import com.fds.core.domain.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal; // 👈 1. 이 임포트 꼭 추가해주세요!
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionConsumer {

    private final TransactionRepository transactionRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "fds.transaction.request", groupId = "fds-core-group")
    @Transactional
    public void consumeTransaction(String message) {
        try {
            log.info("📨 [Kafka Consumer] 메시지 수신: {}", message);

            Map<String, Object> map = objectMapper.readValue(message, Map.class);

            TransactionEntity entity = TransactionEntity.builder()
                    .userId((String) map.get("userId"))
                    .amount(new BigDecimal(String.valueOf(map.get("amount")))) 
                    .merchantName((String) map.get("merchantName"))
                    .country((String) map.get("country"))
                    .timestamp(LocalDateTime.now())
                    .result("PENDING")
                    .build();

            transactionRepository.save(entity);
            log.info("✅ [DB 저장 완료] ID: {}, User: {}, Amount: {}", 
                    entity.getId(), entity.getUserId(), entity.getAmount());

        } catch (Exception e) {
            log.error("❌ 메시지 처리 중 오류 발생: {}", e.getMessage(), e);
        }
    }
}