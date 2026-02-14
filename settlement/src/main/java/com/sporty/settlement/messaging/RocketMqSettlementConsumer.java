package com.sporty.settlement.messaging;

import com.sporty.settlement.contract.BetSettlementMessage;
import com.sporty.settlement.config.RocketMqConsumerProperties;
import com.sporty.settlement.metrics.SettlementMetrics;
import com.sporty.settlement.service.BetSettlementService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(prefix = "app.rocketmq", name = "consumer-enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
@RequiredArgsConstructor
public class RocketMqSettlementConsumer {

    private final ObjectMapper objectMapper;
    private final BetSettlementService settlementService;
    private final RocketMqConsumerProperties properties;
    private final SettlementMetrics settlementMetrics;

    private DefaultMQPushConsumer consumer;
    private volatile boolean started;

    @PostConstruct
    public void start() {
        consumer = new DefaultMQPushConsumer(properties.getConsumerGroup());
        consumer.setNamesrvAddr(properties.getNamesrvAddr());

        try {
            consumer.subscribe(properties.getTopic(), "*");
            consumer.registerMessageListener((MessageListenerConcurrently) this::handleMessages);
        } catch (MQClientException exception) {
            throw new IllegalStateException("Failed to initialize RocketMQ consumer", exception);
        }

        int maxAttempts = Math.max(1, properties.getMaxRetries());
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                consumer.start();
                started = true;
                log.info("RocketMQ consumer started, topic={}, namesrv={}", properties.getTopic(), properties.getNamesrvAddr());
                return;
            } catch (MQClientException exception) {
                if (attempt == maxAttempts) {
                    throw new IllegalStateException("Unable to start RocketMQ consumer", exception);
                }
                log.warn("RocketMQ consumer start failed attempt={}/{}; retrying", attempt, maxAttempts, exception);
                sleepBeforeRetry();
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        if (started && consumer != null) {
            consumer.shutdown();
            log.info("RocketMQ consumer stopped");
        }
    }

    private ConsumeConcurrentlyStatus handleMessages(java.util.List<MessageExt> messages,
                                                     org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext context) {
        for (MessageExt messageExt : messages) {
            if (messageExt.getReconsumeTimes() > 0) {
                settlementMetrics.incrementSettlementRedelivered();
            }
            String payload = new String(messageExt.getBody(), StandardCharsets.UTF_8);
            try {
                BetSettlementMessage message = objectMapper.readValue(payload, BetSettlementMessage.class);
                settlementMetrics.incrementSettlementConsumed();
                settlementService.settle(message);
            } catch (Exception exception) {
                log.error("Failed to consume settlement payload={}", payload, exception);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(Math.max(0L, properties.getRetryDelayMs()));
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while starting RocketMQ consumer", interruptedException);
        }
    }
}
