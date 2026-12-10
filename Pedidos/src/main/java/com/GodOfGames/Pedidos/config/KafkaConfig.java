package com.GodOfGames.Pedidos.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Topics de Kafka que usa el microservicio de Pedidos.
 * Consume "stock-reservado" y "stock-fallido" para actualizar el estado del pedido.
 */
@Configuration
public class KafkaConfig {

    // En el cluster de 3 brokers: 3 particiones y replicacion 3 (configurable por propiedad).
    @Value("${kafka.topics.partitions:3}")
    private int partitions;

    @Value("${kafka.topics.replicas:3}")
    private int replicas;

    public static final String TOPIC_PEDIDO_CREADO = "pedido-creado";
    public static final String TOPIC_STOCK_RESERVADO = "stock-reservado";
    public static final String TOPIC_STOCK_FALLIDO = "stock-fallido";
    public static final String TOPIC_ORDERS_EVENTS = "orders.events";
    public static final String TOPIC_AUDIT_TIMELINE = "audit.timeline";

    @Bean
    public NewTopic topicOrdersEvents() {
        return TopicBuilder.name(TOPIC_ORDERS_EVENTS).partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicAuditTimeline() {
        return TopicBuilder.name(TOPIC_AUDIT_TIMELINE).partitions(partitions).replicas(replicas).build();
    }

    // Dead Letter Topics de los topics que Pedidos consume
    @Bean
    public NewTopic topicStockReservadoDlt() {
        return TopicBuilder.name(TOPIC_STOCK_RESERVADO + ".DLT").partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicStockFallidoDlt() {
        return TopicBuilder.name(TOPIC_STOCK_FALLIDO + ".DLT").partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicStockReservado() {
        return TopicBuilder.name(TOPIC_STOCK_RESERVADO).partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicStockFallido() {
        return TopicBuilder.name(TOPIC_STOCK_FALLIDO).partitions(partitions).replicas(replicas).build();
    }
}