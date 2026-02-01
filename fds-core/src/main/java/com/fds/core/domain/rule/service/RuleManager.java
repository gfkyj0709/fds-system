package com.fds.core.domain.rule.service;

import com.fds.core.domain.rule.entity.Fact;
import com.fds.core.domain.rule.entity.RuleEntity;
// 👇 여기가 틀렸었습니다! infrastructure -> util 로 변경해주세요.
import com.fds.core.domain.rule.util.PostfixConverter; 
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.repository.RuleRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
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
    
    // Key: Fact ID (#F.xxxx)
    private final Map<String, Fact> factCache = new ConcurrentHashMap<>();

    /**
     * ✅ 변경됨: @EventListener 사용
     * ApplicationReadyEvent: 모든 초기화(data.sql 포함)가 다 끝나고 서버가 뜰 준비가 됐을 때 실행됨
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public synchronized void refreshRules() {
        log.info("==================================================");
        log.info("🔄 [RuleManager] 룰 & 팩트 데이터 로딩 시작");
        log.info("==================================================");
        long start = System.currentTimeMillis();

        // 1. 팩트 로딩 & 이름 매핑 준비
        List<Fact> allFacts = factRepository.findAll();
        factCache.clear();
        
        // 🔹 [New] 이름으로 ID를 찾기 위한 맵 (예: "고액금액체크" -> "#F.0001")
        Map<String, String> factNameMap = new HashMap<>();

        for (Fact fact : allFacts) {
            factCache.put(fact.getFactId(), fact);
            
            // 팩트 이름이 있다면 매핑에 추가
            if (fact.getFactName() != null) {
                factNameMap.put(fact.getFactName(), fact.getFactId());
            }
        }
        log.info("📦 팩트(Fact) 로드 완료: 총 {}개", factCache.size());

        // 2. 룰 로딩 및 파싱
        List<RuleEntity> rules = ruleRepository.findByIsActiveTrueOrderByPriorityAsc();
        List<RuleEntity> validRules = new ArrayList<>();

        for (RuleEntity rule : rules) {
            try {
                // 🔹 [Step 1] 원본 수식 가져오기 (예: "고액금액체크 >= 1000000")
                String rawExpression = rule.getExpression();

                // 🔹 [Step 2] 이름을 ID로 치환 (예: "#F.0001 >= 1000000")
                String idExpression = replaceNamesWithIds(rawExpression, factNameMap);

                // 🔹 [Step 3] Postfix 변환 (예: ["#F.0001", "1000000", ">="])
                List<String> postfix = postfixConverter.convertToPostfix(idExpression);
                
                rule.setPostfixExpression(postfix);
                validRules.add(rule);

                // 로그용: 변환 과정을 잠시 저장해둘 수 없으니 로그에 바로 찍습니다.
                log.debug("Rule[{}] 변환: {} -> {} -> {}", 
                        rule.getRuleName(), rawExpression, idExpression, postfix);

            } catch (Exception e) {
                log.error("❌ 룰 파싱 실패 (제외됨): ID={}, Name={}, Err={}", rule.getRuleId(), rule.getRuleName(), e.getMessage());
            }
        }

        // 3. 메모리 적용
        this.activeRules = validRules;

        // 4. 상세 로그 리포트 출력
        long end = System.currentTimeMillis();
        log.info("\n📊 [현재 적용된 FDS 룰 리스트]");
        log.info("--------------------------------------------------");
        
        for (RuleEntity r : activeRules) {
            String postfixStr = String.join(" ", r.getPostfixExpression());
            log.info("🔹 [{}] {}", r.getRuleId(), r.getRuleName());
            log.info("   ㄴ 설명: {}", r.getDescription());
            // 로그에는 원본 수식과 최종 변환된 후위표기식을 보여줍니다.
            log.info("   ㄴ 수식: {}  ->  (변환) {}", r.getExpression(), postfixStr);
            log.info("--------------------------------------------------");
        }
        
        log.info("✅ 로딩 완료 (소요시간: {}ms). 총 활성 룰: {}개\n", (end - start), activeRules.size());
    }

    /**
     * 🔹 [New] 수식 문자열에서 팩트 이름을 찾아 ID로 바꿔주는 메소드
     */
    private String replaceNamesWithIds(String expression, Map<String, String> nameMap) {
        if (expression == null) return "";
        
        String result = expression;
        // 등록된 모든 팩트 이름을 순회하며 치환
        // (단순 문자열 치환 방식. 띄어쓰기가 잘 되어 있다고 가정)
        for (Map.Entry<String, String> entry : nameMap.entrySet()) {
            String name = entry.getKey();     // 예: "고액금액체크"
            String id = entry.getValue();     // 예: "#F.0001"
            
            if (result.contains(name)) {
                result = result.replace(name, id);
            }
        }
        return result;
    }

    public Fact getFact(String factId) {
        return factCache.get(factId);
    }
}