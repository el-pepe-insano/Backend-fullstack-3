package com.GodOfGames.Pedidos.messaging;

import com.GodOfGames.Pedidos.config.KafkaConfig;
import com.GodOfGames.Pedidos.models.EstadoPedido;
import com.GodOfGames.Pedidos.repositories.PedidoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "kafka.listeners.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class PedidoEventListener {

    private final PedidoRepository pedidoRepository;

    @KafkaListener(topics = KafkaConfig.TOPIC_STOCK_RESERVADO)
    public void handleStockReservado(StockReservadoEvent event) {
        log.info("Stock reservado exitosamente para pedidoId: {}", event.getPedidoId());
        pedidoRepository.findById(event.getPedidoId()).ifPresent(pedido -> {
            pedido.setEstado(EstadoPedido.COMPLETADO);
            pedidoRepository.save(pedido);
            log.info("Pedido {} marcado como COMPLETADO", event.getPedidoId());
        });
    }

    @KafkaListener(topics = KafkaConfig.TOPIC_STOCK_FALLIDO)
    public void handleStockFallido(StockReservadoEvent event) {
        log.error("Stock insuficiente para pedidoId: {} - {}", event.getPedidoId(), event.getMensaje());
        pedidoRepository.findById(event.getPedidoId()).ifPresent(pedido -> {
            pedido.setEstado(EstadoPedido.CANCELADO);
            pedidoRepository.save(pedido);
            log.info("Pedido {} marcado como CANCELADO", event.getPedidoId());
        });
    }
}