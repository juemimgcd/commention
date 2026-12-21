package com.hmdp.service.impl;

import com.hmdp.mapper.SeckillActivityInitMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SeckillActivityInitJob {
    private final SeckillActivityInitMapper mapper;
    private final SeckillActivityInitializer initializer;

    @Scheduled(fixedDelayString = "${hmdp.seckill.init-delay-ms}")
    public void run() {
        for (Long id : mapper.due(16)) {
            try {
                // 两次跨 Bean 调用，必须各自提交；本方法不能加外层事务。
                initializer.prepare(id);
                initializer.activate(id);
            } catch (RuntimeException e) {
                log.error("活动初始化待恢复 voucherId={}", id, e);
                mapper.defer(id);
            }
        }
    }
}