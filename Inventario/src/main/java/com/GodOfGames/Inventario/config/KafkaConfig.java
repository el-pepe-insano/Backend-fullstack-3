package com.GodOfGames.Inventario.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Topics de Kafka que usa el microservicio de Inventario.
 * Consume "pedido-creado" y publica el resultado en "stock-reservado" o "stock-fallido".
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

    @Bean
    public NewTopic topicPedidoCreado() {
        return TopicBuilder.name(TOPIC_PEDIDO_CREADO).partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicStockReservado() {
        return TopicBuilder.name(TOPIC_STOCK_RESERVADO).partitions(partitions).replicas(replicas).build();
    }

    // Dead Letter Topic de pedido-creado
    @Bean
    public NewTopic topicPedidoCreadoDlt() {
        return TopicBuilder.name(TOPIC_PEDIDO_CREADO + ".DLT").partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicStockFallido() {
        return TopicBuilder.name(TOPIC_STOCK_FALLIDO).partitions(partitions).replicas(replicas).build();
    }
}