package com.sporty.matcher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@ConfigurationProperties(prefix = "app.rocketmq")
@Getter
@Setter
@NoArgsConstructor
public class RocketMqProperties {

    private String namesrvAddr;
    private String producerGroup;
    private String topic;
    private int sendTimeoutMs = 5000;
    private int maxRetries = 15;
    private long retryDelayMs = 2000L;

}
