package com.fds.core;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class KafkaIntegrationTest {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    private String receivedMessage;
    private CountDownLatch latch = new CountDownLatch(1);

    @Test
    void testKafkaSendAndReceive() throws InterruptedException {
        String message = "FDS-Transaction-Data-001";
        
        // 1. Kafka로 메시지 전송
        kafkaTemplate.send("fds-topic", message);

        // 2. 메시지 수신 대기 (최대 5초)
        latch.await(5, TimeUnit.SECONDS);

        // 3. 검증
        assertThat(receivedMessage).isEqualTo(message);
    }

    @KafkaListener(topics = "fds-topic", groupId = "test-group")
    public void receive(String payload) {
        this.receivedMessage = payload;
        latch.countDown();
    }
}