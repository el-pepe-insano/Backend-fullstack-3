package com.GodOfGames.Pedidos.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Topics de Kafka que usa el microservicio de Pedidos.
 * Consume "stock-reservado" y "stock-fallido" para actualizar el estado del pedido.
 */
@Configuration
public class KafkaConfig {

    public static final String TOPIC_PEDIDO_CREADO = "pedido-creado";
    public static final String TOPIC_STOCK_RESERVADO = "stock-reservado";
    public static final String TOPIC_STOCK_FALLIDO = "stock-fallido";

    @Bean
    public NewTopic topicStockReservado() {
        return TopicBuilder.name(TOPIC_STOCK_RESERVADO).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic topicStockFallido() {
        return TopicBuilder.name(TOPIC_STOCK_FALLIDO).partitions(1).replicas(1).build();
    }
}