package com.GodOfGames.Notificaciones.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka en Notificaciones: consume los eventos de auditoria que publica Pedidos y registra los
 * mensajes que terminan en cualquier Dead Letter Topic (*.DLT).
 */
@Configuration
public class KafkaConfig {

    public static final String TOPIC_ORDERS_EVENTS = "orders.events";
    public static final String TOPIC_AUDIT_TIMELINE = "audit.timeline";
    public static final String DLT_FACTORY = "dltListenerContainerFactory";

    @Value("${kafka.topics.partitions:3}")
    private int partitions;

    @Value("${kafka.topics.replicas:3}")
    private int replicas;

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Bean
    public NewTopic topicOrdersEventsDlt() {
        return TopicBuilder.name(TOPIC_ORDERS_EVENTS + ".DLT").partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicAuditTimelineDlt() {
        return TopicBuilder.name(TOPIC_AUDIT_TIMELINE + ".DLT").partitions(partitions).replicas(replicas).build();
    }

    /** Fabrica que lee los DLT como texto plano (sin intentar convertirlos a JSON). */
    @Bean(DLT_FACTORY)
    public ConcurrentKafkaListenerContainerFactory<String, String> dltListenerContainerFactory() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        cfg.put(ConsumerConfig.GROUP_ID_CONFIG, "notificaciones-dlt");
        cfg.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        cfg.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        cfg.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        // detecta rapido los DLT que se crean despues de arrancar
        cfg.put(ConsumerConfig.METADATA_MAX_AGE_CONFIG, 10000);
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(new DefaultKafkaConsumerFactory<>(cfg));
        return factory;
    }
}