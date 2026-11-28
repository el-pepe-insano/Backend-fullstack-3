package com.GodOfGames.Usuarios.Z.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Topics de Kafka que usa el microservicio de Usuarios (productor).
 * Reemplaza a SqsConfig: aqui solo se declara el topic; Spring Boot crea el KafkaTemplate
 * a partir de las propiedades spring.kafka.* (application.properties).
 */
@Configuration
public class KafkaConfig {

    public static final String TOPIC_RECUPERACION = "recuperacion-contrasena";

    @Bean
    public NewTopic topicRecuperacion() {
        return TopicBuilder.name(TOPIC_RECUPERACION).partitions(1).replicas(1).build();
    }
}