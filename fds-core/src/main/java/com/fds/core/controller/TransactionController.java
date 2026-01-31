package com.fds.core.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fds.core.domain.rule.service.RuleManager; // 👈 import 확인
import com.fds.core.domain.transaction.entity.TransactionEntity;
import com.fds.core.domain.transaction.service.FdsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/transaction")
@RequiredArgsConstructor
public class TransactionController {

    private final FdsService fdsService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RuleManager ruleManager; // 👈 룰 매니저 주입

    // ✅ 1. 룰 강제 새로고침 API (이걸 호출해야 룰이 로드됩니다)
    @GetMapping("/refresh")
    public String refreshRules() {
        log.info("📢 사용자 요청에 의해 룰을 다시 로드합니다.");
        ruleManager.refreshRules(); 
        
        int count = ruleManager.getActiveRules().size();
        return "✅ 룰 새로고침 완료! 현재 적용된 룰 개수: " + count + "개";
    }

    // 2. 결제 요청 API
    @PostMapping("/auth")
    public ResponseEntity<AuthResponse> authenticate(@RequestBody TransactionEntity tx) {
        
        // 트랙 B (비동기)
        sendToPipeline(tx);

        // 트랙 A (동기 판단)
        boolean isBlocked = fdsService.evaluateTransaction(tx);

        AuthResponse response = isBlocked 
                ? new AuthResponse("DENY", "🚨 이상 거래가 감지되었습니다.") 
                : new AuthResponse("ALLOW", "✅ 정상 승인");

        return ResponseEntity.ok(response);
    }

    private void sendToPipeline(TransactionEntity tx) {
        try {
            String json = objectMapper.writeValueAsString(tx);
            kafkaTemplate.send("fds.ingest.raw", json);
        } catch (Exception e) {
            log.error("Kafka Error: {}", e.getMessage());
        }
    }

    public record AuthResponse(String status, String message) {}
}