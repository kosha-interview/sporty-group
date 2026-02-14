package com.sporty.settlement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@ConfigurationProperties(prefix = "app.rocketmq")
@Getter
@Setter
@NoArgsConstructor
public class RocketMqConsumerProperties {

    private String namesrvAddr;
    private String consumerGroup;
    private String topic;
    private boolean consumerEnabled = true;
    private int maxRetries = 20;
    private long retryDelayMs = 2000L;
}
