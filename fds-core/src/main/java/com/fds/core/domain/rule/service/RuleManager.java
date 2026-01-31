package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.infrastructure.PostfixConverter;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.repository.RuleRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
// import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class RuleManager {

    private final RuleRepository ruleRepository;
    private final FactRepository factRepository;
    private final PostfixConverter postfixConverter;

    @Getter
    private List<RuleEntity> activeRules = new ArrayList<>();
    private final Map<String, Fact> factCache = new ConcurrentHashMap<>();

    /**
     * ✅ 변경됨: @PostConstruct 대신 @EventListener 사용
     * ApplicationReadyEvent: 모든 초기화(data.sql 포함)가 다 끝나고 서버가 뜰 준비가 됐을 때 실행됨
     */
    // @PostConstruct
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public synchronized void refreshRules() {
        log.info("==================================================");
        log.info("🔄 [RuleManager] 룰 & 팩트 데이터 로딩 시작");
        log.info("==================================================");
        long start = System.currentTimeMillis();

        // 1. 팩트 로딩
        List<Fact> allFacts = factRepository.findAll();
        factCache.clear();
        for (Fact fact : allFacts) {
            factCache.put(fact.getFactId(), fact);
        }
        log.info("📦 팩트(Fact) 로드 완료: 총 {}개", factCache.size());

        // 2. 룰 로딩 및 파싱
        List<RuleEntity> rules = ruleRepository.findByIsActiveTrueOrderByPriorityAsc();
        List<RuleEntity> validRules = new ArrayList<>();

        for (RuleEntity rule : rules) {
            try {
                // Postfix 변환 (핵심 로직)
                List<String> postfix = postfixConverter.convertToPostfix(rule.getExpression());
                rule.setPostfixExpression(postfix);
                validRules.add(rule);
            } catch (Exception e) {
                log.error("❌ 룰 파싱 실패 (제외됨): ID={}, Name={}, Err={}", rule.getRuleId(), rule.getRuleName(), e.getMessage());
            }
        }

        // 3. 메모리 적용
        this.activeRules = validRules;

        // ✅ 4. [New] 상세 로그 리포트 출력 (요청하신 부분)
        long end = System.currentTimeMillis();
        log.info("\n📊 [현재 적용된 FDS 룰 리스트]");
        log.info("--------------------------------------------------");
        
        for (RuleEntity r : activeRules) {
            String postfixStr = String.join(" ", r.getPostfixExpression());
            log.info("🔹 [{}] {}", r.getRuleId(), r.getRuleName());
            log.info("   ㄴ 설명: {}", r.getDescription());
            log.info("   ㄴ 수식: {}  ->  (변환) {}", r.getExpression(), postfixStr);
            log.info("--------------------------------------------------");
        }
        
        log.info("✅ 로딩 완료 (소요시간: {}ms). 총 활성 룰: {}개\n", (end - start), activeRules.size());
    }

    public Fact getFact(String factId) {
        return factCache.get(factId);
    }
}