package com.fds.core.domain.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.RuleRepository;
import com.fds.core.domain.rule.service.RuleEngineService;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionConsumer {

    private final ObjectMapper objectMapper;          // JSON 변환용
    private final RuleEngineService ruleEngineService; // 우리가 만든 엔진
    private final RuleRepository ruleRepository;       // 룰 조회용

    /**
     * Kafka 리스너
     * topics: 수신할 토픽 이름
     * groupId: 컨슈머 그룹 ID (여러 인스턴스가 띄워져도 중복 처리 방지)
     */
    @KafkaListener(topics = "fds.transactions", groupId = "fds-core-group")
    public void consumeTransaction(String message) {
        try {
            TransactionEntity tx = objectMapper.readValue(message, TransactionEntity.class);
            
            // 1. 활성화된 룰 로딩
            List<RuleEntity> activeRules = ruleRepository.findAllByIsActiveTrue();
            
            // ⭐ [추가] 로드 로그
            log.info("🔍 Transaction[{}] 검사 시작. 로드된 룰 개수: {}개", tx.getUserId(), activeRules.size());

            for (RuleEntity rule : activeRules) {
                boolean isDetected = ruleEngineService.evaluate(rule, tx);
                // (evaluate 내부에서 상세 로그를 찍으므로 여기서는 제거해도 됨)
            }

        } catch (Exception e) {
            log.error("메시지 처리 중 오류 발생: {}", message, e);
        }
    }
}