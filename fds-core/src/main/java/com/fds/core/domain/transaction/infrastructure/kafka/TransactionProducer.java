package com.fds.core.domain.transaction.infrastructure.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Kafka 토픽(fds.transaction.request)으로 거래 정보 전송
     */
    public void sendTransaction(TransactionEntity tx) {
        String topic = "fds.transaction.request";
        try {
            // 1. 객체(Entity) -> JSON 문자열 변환
            String jsonMessage = objectMapper.writeValueAsString(tx);
            
            // 2. Kafka 전송
            kafkaTemplate.send(topic, jsonMessage);
            log.info("📤 [Kafka Producer] 메시지 전송 성공: User={}, Amount={}", tx.getUserId(), tx.getAmount());

        } catch (JsonProcessingException e) {
            log.error("❌ JSON 변환 오류로 전송 실패: {}", e.getMessage());
        }
    }
}