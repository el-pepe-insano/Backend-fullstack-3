package com.GodOfGames.Inventario.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Topics de Kafka que usa el microservicio de Inventario.
 * Consume "pedido-creado" y publica el resultado en "stock-reservado" o "stock-fallido".
 */
@Configuration
public class KafkaConfig {

    public static final String TOPIC_PEDIDO_CREADO = "pedido-creado";
    public static final String TOPIC_STOCK_RESERVADO = "stock-reservado";
    public static final String TOPIC_STOCK_FALLIDO = "stock-fallido";

    @Bean
    public NewTopic topicPedidoCreado() {
        return TopicBuilder.name(TOPIC_PEDIDO_CREADO).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic topicStockReservado() {
        return TopicBuilder.name(TOPIC_STOCK_RESERVADO).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic topicStockFallido() {
        return TopicBuilder.name(TOPIC_STOCK_FALLIDO).partitions(1).replicas(1).build();
    }
}