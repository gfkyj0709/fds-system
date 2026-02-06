package com.fds.core.domain.rule.entity;

public enum ActionType {
    ALLOW,          // 허용 (00)
    BLOCK_CARD,     // 카드결제만 차단 (타 수단 유도)
    REQUIRE_OTP,    // 추가 인증 요구
    BLOCK_ALL,      // 전면 차단 (99)
    MONITORING      // 차단은 안 하고 로그만 남김 (테스트용)
}