package com.fds.core.domain.transaction.service;

import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.repository.RuleRepository;
import com.fds.core.domain.rule.service.RuleEngineService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.atLeastOnce;

@SpringBootTest
@ActiveProfiles("test")
class TransactionConsumerTest {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private RuleRepository ruleRepository;

    @Autowired
    private FactRepository factRepository;

    @SpyBean
    private RuleEngineService ruleEngineService;

    @BeforeEach
    void setUp() {
        setupTestData();
    }

    @Test
    @DisplayName("Real Docker 환경 테스트: Kafka 메시지 발행 -> Consumer -> Rule Engine -> DB 조회")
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

        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            verify(ruleEngineService, atLeastOnce()).evaluate(any(RuleEntity.class), any(TransactionEntity.class));
        });
        
        System.out.println("✅ Docker 환경 통합 테스트 성공!");
    }

    private void setupTestData() {
        ruleRepository.deleteAll();
        factRepository.deleteAll();

        // Builder 패턴으로 수정
        RuleEntity rule = RuleEntity.builder()
                .ruleCode("R.DOCKER")
                .ruleName("도커_테스트_룰")
                .expression("F.DOCKER.01")
                .isActive(true)
                .priority(1)
                .build();
        ruleRepository.save(rule);

        PayloadFact fact = new PayloadFact();
        ReflectionTestUtils.setField(fact, "factCode", "F.DOCKER.01");
        ReflectionTestUtils.setField(fact, "factName", "금액체크");
        ReflectionTestUtils.setField(fact, "conditionScript", "amount >= 1000000");
        factRepository.save(fact);
    }
}