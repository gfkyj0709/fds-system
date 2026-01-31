package com.fds.core.domain.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.RuleRepository;
import com.fds.core.domain.rule.service.RuleEngineService;
import com.fds.core.domain.rule.service.RuleManager;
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

    private final ObjectMapper objectMapper;
    private final RuleEngineService ruleEngineService;
    // private final RuleRepository ruleRepository; ❌ 제거 (더 이상 직접 DB 조회 안 함)
    private final RuleManager ruleManager;          // ✅ 추가 (캐시 매니저 사용)

    @KafkaListener(topics = "fds.ingest.raw", groupId = "fds-core-group")
    public void consumeTransaction(String message) {
        try {
            TransactionEntity tx = objectMapper.readValue(message, TransactionEntity.class);
            
            // 1. 캐시된 룰 가져오기 (DB 조회 0회) 🚀
            List<RuleEntity> activeRules = ruleManager.getActiveRules();
            
            // ... (이하 로직 동일)
            for (RuleEntity rule : activeRules) {
                ruleEngineService.evaluate(rule, tx);
            }

        } catch (Exception e) {
            log.error("메시지 처리 중 오류 발생: {}", message, e);
        }
    }
}