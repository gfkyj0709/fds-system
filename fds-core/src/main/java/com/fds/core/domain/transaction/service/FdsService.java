package com.fds.core.domain.transaction.service;

import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.service.RuleEngineService;
import com.fds.core.domain.rule.service.RuleManager;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FdsService {

    private final RuleManager ruleManager;
    private final RuleEngineService ruleEngineService;

    /**
     * [Track A: 고속도로]
     * 오직 메모리(Redis/Local Cache)만 참조하여 1초 이내에 승인/거절 판단
     */
    public boolean evaluateTransaction(TransactionEntity tx) {
        long start = System.currentTimeMillis();
        boolean isBlocked = false;

        // 1. 활성 룰 가져오기 (메모리 조회)
        List<RuleEntity> activeRules = ruleManager.getActiveRules();

        // 2. 룰 평가 (하나라도 걸리면 즉시 차단 - Fail Fast)
        for (RuleEntity rule : activeRules) {
            if (ruleEngineService.evaluate(rule, tx)) {
                log.warn("🚨 이상 거래 탐지! Rule: {}, User: {}", rule.getRuleName(), tx.getUserId());
                isBlocked = true;
                break; // 더 볼 것도 없이 차단
            }
        }

        long duration = System.currentTimeMillis() - start;
        log.info("⚡ [Fast-Track] 판단 완료. 결과: {}, 소요시간: {}ms", isBlocked ? "BLOCK" : "PASS", duration);
        
        return isBlocked;
    }
}