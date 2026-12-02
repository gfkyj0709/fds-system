package com.fds.core.domain.transaction.service;

import com.fds.core.domain.rule.entity.PayloadFact;
import com.fds.core.domain.rule.entity.RuleEntity;
import com.fds.core.domain.rule.repository.FactRepository;
import com.fds.core.domain.rule.repository.RuleRepository;
import com.fds.core.domain.rule.service.RuleManager;
import com.fds.core.domain.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
class TransactionConsumerTest {

    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired private RuleRepository ruleRepository;
    @Autowired private FactRepository factRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private RuleManager ruleManager;

    @BeforeEach
    void setUp() {
        setupTestData();
    }

    @Test
    @DisplayName("Kafka 메시지 수신 -> 거래 저장")
    void testKafkaFlow() {
        String jsonMessage = """
            {
                "userId": "real_docker_user",
                "amount": 2000000,
                "country": "KR",
                "merchantName": "DockerShop"
            }
        """;

        long before = transactionRepository.count();
        kafkaTemplate.send("fds.transaction.request", jsonMessage);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(transactionRepository.count()).isEqualTo(before + 1));

        System.out.println("✅ Kafka 메시지 -> 거래 저장 테스트 성공!");
    }

    private void setupTestData() {
        ruleRepository.deleteAll();
        factRepository.deleteAll();

        // 1. 팩트 저장
        PayloadFact fact = new PayloadFact();
        ReflectionTestUtils.setField(fact, "factId", "F.DOCKER.01");
        ReflectionTestUtils.setField(fact, "factName", "금액체크");
        ReflectionTestUtils.setField(fact, "conditionScript", "amount >= 1000000");
        factRepository.save(fact);

        // 2. 룰 저장
        RuleEntity rule = RuleEntity.builder()
                .ruleId("R.DOCKER")
                .ruleName("도커_테스트_룰")
                .expression("F.DOCKER.01")
                .isActive(true)
                .priority(1)
                .build();
        ruleRepository.save(rule);

        // DB에 넣은 내용을 캐시에 반영한다.
        // 이 과정이 없으면 서버 기동 시점의 빈 DB만 캐시에 남는다.
        ruleManager.refreshRules();
    }
}