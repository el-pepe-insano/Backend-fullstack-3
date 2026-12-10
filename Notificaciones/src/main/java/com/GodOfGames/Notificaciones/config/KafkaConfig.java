package com.GodOfGames.Notificaciones.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Topics de Kafka que usa el microservicio de Notificaciones (consumidor) y su manejo de errores.
 */
@Configuration
public class KafkaConfig {

    // En el cluster de 3 brokers: 3 particiones y replicacion 3 (configurable por propiedad).
    @Value("${kafka.topics.partitions:3}")
    private int partitions;

    @Value("${kafka.topics.replicas:3}")
    private int replicas;

    public static final String TOPIC_RECUPERACION = "recuperacion-contrasena";
    // Dead Letter Topic: aqui se envian los mensajes que siguen fallando despues de los reintentos
    public static final String TOPIC_RECUPERACION_DLT = TOPIC_RECUPERACION + ".DLT";

    @Bean
    public NewTopic topicRecuperacion() {
        return TopicBuilder.name(TOPIC_RECUPERACION).partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic topicRecuperacionDlt() {
        return TopicBuilder.name(TOPIC_RECUPERACION_DLT).partitions(partitions).replicas(replicas).build();
    }

    /**
     * Si el listener lanza una excepcion (por ejemplo, falla el envio del correo), se reintenta
     * 3 veces con 2 segundos de espera; si sigue fallando, el mensaje se publica en el DLT
     * en vez de perderse. Spring Boot asocia este bean a los @KafkaListener automaticamente.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(2000L, 3L));
    }
}