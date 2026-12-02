package com.fds.core.domain.transaction.service;

import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.service.RedisService;
import com.fds.core.domain.rule.service.RuleEngineService;
import com.fds.core.domain.rule.service.RuleManager;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import com.fds.core.domain.transaction.infrastructure.kafka.TransactionProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FdsService {

    private final TransactionProducer producer;
    private final RuleManager ruleManager;
    private final RuleEngineService ruleEngineService;
    private final RedisService redisService;

    public String processTransaction(TransactionEntity tx) {
        long start = System.currentTimeMillis();

        // 최근 1분 거래 횟수를 증가시킨다 (속도 룰의 입력값)
        long count = redisService.incrementTransactionCount(tx.getUserId());

        // 룰 가져오기
        List<RuleEntity> activeRules = ruleManager.getActiveRules();
        boolean isBlocked = false;

        // 룰 평가
        for (RuleEntity rule : activeRules) {
            boolean result = ruleEngineService.evaluate(rule, tx);
            if (result) {
                log.warn("🚨 이상 거래 탐지! Rule: {}, User: {}", rule.getRuleName(), tx.getUserId());
                isBlocked = true;
                break; // 하나라도 걸리면 즉시 차단
            }
        }

        long duration = System.currentTimeMillis() - start;
        log.info("⚡ [Fast-Track] 판단 완료. 결과: {}, 횟수: {}, 소요시간: {}ms", 
                isBlocked ? "BLOCK" : "PASS", count, duration);

        // 차단 안 됐을 때만 Kafka로 전송 (DB 저장용)
        if (!isBlocked) {
            producer.sendTransaction(tx);
        } else {
            tx.setResult("BLOCK"); // 차단 상태로 설정 (필요 시 별도 저장 로직 추가 가능)
        }

        return isBlocked ? "DENY" : "PASS";
    }
}