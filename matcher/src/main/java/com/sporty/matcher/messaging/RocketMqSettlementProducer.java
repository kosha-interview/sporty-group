package com.sporty.matcher.messaging;

import com.sporty.matcher.config.RocketMqProperties;
import com.sporty.settlement.contract.BetSettlementMessage;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class RocketMqSettlementProducer {

    private final ObjectMapper objectMapper;
    private final RocketMqProperties properties;
    private DefaultMQProducer producer;
    private volatile boolean started;

    @PostConstruct
    public void start() {
        producer = new DefaultMQProducer(properties.getProducerGroup());
        producer.setNamesrvAddr(properties.getNamesrvAddr());
        producer.setSendMsgTimeout(properties.getSendTimeoutMs());
        int maxAttempts = Math.max(1, properties.getMaxRetries());
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                producer.start();
                started = true;
                log.info("RocketMQ producer started, topic={}, namesrv={}", properties.getTopic(), properties.getNamesrvAddr());
                return;
            } catch (MQClientException exception) {
                if (attempt == maxAttempts) {
                    throw new IllegalStateException("Unable to start RocketMQ producer", exception);
                }
                log.warn("RocketMQ producer start failed attempt={}/{}; retrying", attempt, maxAttempts, exception);
                sleepBeforeRetry();
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        if (started) {
            producer.shutdown();
            log.info("RocketMQ producer stopped");
        }
    }

    public void send(BetSettlementMessage settlementMessage) {
        if (!started) {
            throw new IllegalStateException("RocketMQ producer is not started");
        }
        try {
            String payload = objectMapper.writeValueAsString(settlementMessage);
            Message message = new Message(properties.getTopic(), payload.getBytes(StandardCharsets.UTF_8));
            producer.send(message);
            log.info("Dispatched settlement betId={} to topic={}", settlementMessage.betId(), properties.getTopic());
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize settlement message", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to send settlement message to RocketMQ", exception);
        }
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(Math.max(0L, properties.getRetryDelayMs()));
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while starting RocketMQ producer", interruptedException);
        }
    }
}
