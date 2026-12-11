package com.GodOfGames.Pedidos.messaging;

import com.GodOfGames.Pedidos.config.KafkaConfig;
import com.GodOfGames.Pedidos.models.Pedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Publica eventos de dominio de los pedidos en Kafka ("orders.events" y "audit.timeline").
 * Es "best effort": si Kafka no responde se registra un aviso y el pedido igual se guarda.
 * La clave del mensaje es el id del pedido, asi todos los eventos de un pedido quedan en la misma particion.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publicar(String tipo, Pedido pedido) {
        try {
            DomainEvent event = new DomainEvent(
                    UUID.randomUUID().toString(), tipo, pedido.getId(), pedido.getUsuarioId(),
                    pedido.getEstado() == null ? null : pedido.getEstado().name(),
                    pedido.getTotal(), Instant.now().toString(), "pedidos-service");
            String key = String.valueOf(pedido.getId());
            kafkaTemplate.send(KafkaConfig.TOPIC_ORDERS_EVENTS, key, event);
            kafkaTemplate.send(KafkaConfig.TOPIC_AUDIT_TIMELINE, key, event);
            log.info("Evento {} publicado en Kafka para pedidoId: {}", tipo, pedido.getId());
        } catch (Exception e) {
            log.warn("No se pudo publicar el evento {} del pedido {}: {}", tipo, pedido.getId(), e.getMessage());
        }
    }
}