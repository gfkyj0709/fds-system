package com.fds.core.controller;

import com.fds.core.domain.transaction.entity.TransactionEntity;
import com.fds.core.domain.transaction.service.FdsService;
import com.fds.core.domain.rule.service.RuleManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/transaction")
@RequiredArgsConstructor
public class TransactionController {

    private final FdsService fdsService;
    private final RuleManager ruleManager;

    @PostMapping("/auth")
    public ResponseEntity<String> authorizeTransaction(@RequestBody Map<String, Object> request) {
        log.info("💳 결제 요청 수신: {}", request);

        // Map -> Entity 변환
        TransactionEntity tx = TransactionEntity.builder()
                .userId((String) request.get("userId"))
                .amount(new BigDecimal(String.valueOf(request.get("amount"))))
                .country((String) request.get("country"))
                .merchantName((String) request.get("merchantName"))
                .build();

        // 👇 2. 여기가 수정되었습니다! (evaluateTransaction -> processTransaction)
        String result = fdsService.processTransaction(tx);

        if ("DENY".equals(result)) {
            log.warn("⛔ 거래 차단됨: {}", tx.getUserId());
            return ResponseEntity.ok("BLOCKED");
        }

        return ResponseEntity.ok("ALLOWED");
    }

    @PostMapping("/rules/reload")
    public ResponseEntity<String> reloadRules() {
        log.info("📢 사용자 요청에 의해 룰을 다시 로드합니다.");
        ruleManager.refreshRules();
        int count = ruleManager.getActiveRules().size();
        return ResponseEntity.ok("Rules Reloaded! Active Rules: " + count);
    }
}