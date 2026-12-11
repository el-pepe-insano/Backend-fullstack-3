package com.GodOfGames.Notificaciones.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class KafkaListenersTest {

    @Test
    void auditListenerRegistraElEvento() {
        DomainEvent e = new DomainEvent("id-1", "PEDIDO_CREADO", 1L, "u1", "PENDIENTE", BigDecimal.TEN, "2026-12-10T00:00:00Z", "pedidos-service");
        assertDoesNotThrow(() -> new AuditEventListener().handle(e));
    }

    @Test
    void dltListenerRegistraElMensajeConSusCabeceras() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("pedido-creado.DLT", 0, 0L, "1", "basura");
        record.headers().add("kafka_dlt-original-topic", "pedido-creado".getBytes(StandardCharsets.UTF_8));
        record.headers().add("kafka_dlt-exception-message", "no se pudo deserializar".getBytes(StandardCharsets.UTF_8));
        assertDoesNotThrow(() -> new DeadLetterTopicListener().handle(record));
    }

    @Test
    void dltListenerAceptaMensajeSinCabeceras() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("x.DLT", 0, 0L, null, "m");
        assertDoesNotThrow(() -> new DeadLetterTopicListener().handle(record));
    }
}