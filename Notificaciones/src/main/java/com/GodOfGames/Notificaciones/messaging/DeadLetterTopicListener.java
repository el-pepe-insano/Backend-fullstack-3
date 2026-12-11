package com.GodOfGames.Notificaciones.messaging;

import com.GodOfGames.Notificaciones.config.KafkaConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Lee todos los Dead Letter Topics (*.DLT) del cluster y registra en el log los mensajes no entregados,
 * con el topic de origen y el motivo del error.
 */
@Component
@ConditionalOnProperty(name = "kafka.listeners.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class DeadLetterTopicListener {

    @KafkaListener(topicPattern = ".*\\.DLT", containerFactory = KafkaConfig.DLT_FACTORY)
    public void handle(ConsumerRecord<String, String> record) {
        log.error("[DLT] Mensaje no entregado. dlt={}, topicOrigen={}, offsetOrigen={}, error={}, causa={}, mensaje={}",
                record.topic(),
                header(record, "kafka_dlt-original-topic"),
                header(record, "kafka_dlt-original-offset"),
                header(record, "kafka_dlt-exception-fqcn"),
                header(record, "kafka_dlt-exception-message"),
                record.value());
    }

    static String header(ConsumerRecord<?, ?> record, String name) {
        Header h = record.headers().lastHeader(name);
        if (h == null || h.value() == null) return null;
        if (name.endsWith("original-offset") && h.value().length == 8) {
            return String.valueOf(java.nio.ByteBuffer.wrap(h.value()).getLong());
        }
        return new String(h.value(), StandardCharsets.UTF_8);
    }
}