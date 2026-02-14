package com.sporty.generator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@ConfigurationProperties(prefix = "app.generator")
@Getter
@Setter
@NoArgsConstructor
public class GeneratorProperties {

    private boolean enabled = true;
    private int eventsGeneratedPerSecond = 4;
    private int betsGeneratedPerEvent = 10;
    private int betsWonPerEvent = 5;

}
