package com.fds.core.domain.transaction.service;

import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.repository.RuleRepository;
import com.fds.core.domain.rule.service.RuleEngineService;
import com.fds.core.domain.rule.service.RuleManager;
import com.fds.core.domain.transaction.entity.TransactionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class TransactionConsumerTest {

    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired private RuleRepository ruleRepository;
    @Autowired private FactRepository factRepository;
    @Autowired private RuleManager ruleManager; // 👈 RuleManager 주입

    @SpyBean private RuleEngineService ruleEngineService;

    @BeforeEach
    void setUp() {
        setupTestData();
    }

    @Test
    @DisplayName("Kafka 메시지 -> RuleManager 캐시 조회 -> 엔진 실행 통합 테스트")
    void testKafkaFlow() {
        String jsonMessage = """
            {
                "userId": "real_docker_user",
                "amount": 2000000,
                "country": "KR",
                "merchantName": "DockerShop"
            }
        """;

        kafkaTemplate.send("fds.transactions", jsonMessage);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            // 엔진이 적어도 한 번은 돌았는지 확인
            verify(ruleEngineService, atLeastOnce()).evaluate(any(RuleEntity.class), any(TransactionEntity.class));
        });
        
        System.out.println("✅ RuleManager 기반 통합 테스트 성공!");
    }

    private void setupTestData() {
        ruleRepository.deleteAll();
        factRepository.deleteAll();

        // 1. 팩트 저장
        PayloadFact fact = new PayloadFact();
        ReflectionTestUtils.setField(fact, "factCode", "F.DOCKER.01");
        ReflectionTestUtils.setField(fact, "factName", "금액체크");
        ReflectionTestUtils.setField(fact, "conditionScript", "amount >= 1000000");
        factRepository.save(fact);

        // 2. 룰 저장
        RuleEntity rule = RuleEntity.builder()
                .ruleCode("R.DOCKER")
                .ruleName("도커_테스트_룰")
                .expression("F.DOCKER.01")
                .isActive(true)
                .priority(1)
                .build();
        ruleRepository.save(rule);

        // ⭐ [중요] DB에 넣었으니 매니저한테 "새로고침" 하라고 알려줘야 함!
        // 이걸 안 하면 매니저는 서버 뜰 때 빈 DB만 보고 캐시를 비워둠
        ruleManager.refresh();
    }
}