package com.hmdp.config;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String ORDER_EXCHANGE = "seckill.exchange";
    public static final String ORDER_ROUTING_KEY = "seckill.order";
    public static final String ORDER_QUEUE = "seckill.order.queue";

    public static final String DEAD_EXCHANGE = "seckill.dead.exchange";
    public static final String DEAD_ROUTING_KEY = "seckill.order.dead";
    public static final String DEAD_QUEUE = "seckill.order.dlq";

    @Bean
    public Declarables seckillTopology() {
        DirectExchange exchange = new DirectExchange(ORDER_EXCHANGE, true, false);
        DirectExchange deadExchange = new DirectExchange(DEAD_EXCHANGE, true, false);

        Queue deadQueue = QueueBuilder.durable(DEAD_QUEUE)
                .quorum()
                .withArgument("x-delivery-limit", -1)
                .build();

        Queue orderQueue = QueueBuilder.durable(ORDER_QUEUE)
                .quorum()
                .deadLetterExchange(DEAD_EXCHANGE)
                .deadLetterRoutingKey(DEAD_ROUTING_KEY)
                .withArgument("x-dead-letter-strategy", "at-least-once")
                .withArgument("x-overflow", "reject-publish")
                .withArgument("x-max-length", 100_000L)
                .withArgument("x-delivery-limit", 5)
                .build();

        return new Declarables(
                exchange,
                deadExchange,
                deadQueue,
                orderQueue,
                BindingBuilder.bind(deadQueue).to(deadExchange).with(DEAD_ROUTING_KEY),
                BindingBuilder.bind(orderQueue).to(exchange).with(ORDER_ROUTING_KEY)
        );
    }
}