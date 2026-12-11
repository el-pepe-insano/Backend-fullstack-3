package com.GodOfGames.Notificaciones.messaging;

import com.GodOfGames.Notificaciones.config.KafkaConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consume los eventos de dominio de Pedidos desde Kafka y los registra como linea de tiempo de auditoria. */
@Component
@ConditionalOnProperty(name = "kafka.listeners.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class AuditEventListener {

    @KafkaListener(topics = {KafkaConfig.TOPIC_ORDERS_EVENTS, KafkaConfig.TOPIC_AUDIT_TIMELINE})
    public void handle(DomainEvent event) {
        log.info("AUDITORIA tipo={} pedidoId={} usuarioId={} estado={} total={} origen={} eventId={}",
                event.getType(), event.getPedidoId(), event.getUsuarioId(), event.getEstado(),
                event.getTotal(), event.getSource(), event.getEventId());
    }
}