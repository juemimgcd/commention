package com.hmdp.config;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties("hmdp.seckill")
@Validated
@Getter
@Setter
public class SeckillProperties {
    @Positive private long initDelayMs;
    @Positive @Max(9007199254740991L) private long maxPending;
    @PositiveOrZero private long statusDbAfterSeconds;
    @Positive private int publishDelayMs;
    @Positive private int leaseSeconds;
    @Positive private int retrySeconds;
    @Positive private int confirmSeconds;
    @Positive private int recoveryDelayMs;
}