package com.sporty.matcher;

import com.sporty.matcher.messaging.RocketMqSettlementProducer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class MatcherApplicationTests {

    @MockitoBean
    private RocketMqSettlementProducer rocketMqSettlementProducer;

    @Test
    void contextLoads() {
    }
}
