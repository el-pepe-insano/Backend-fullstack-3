package com.GodOfGames.Pedidos.messaging;

import com.GodOfGames.Pedidos.config.RabbitMQConfig;
import com.GodOfGames.Pedidos.models.Pedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica comandos en RabbitMQ (ticket de cocina y factura). Es "best effort": si el broker no esta
 * disponible se registra un aviso y el pedido igual se guarda.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoCommandPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publicarTicketCocina(Pedido pedido) {
        enviar(RabbitMQConfig.RK_KITCHEN, "TICKET_COCINA", pedido);
    }

    public void publicarFactura(Pedido pedido) {
        enviar(RabbitMQConfig.RK_INVOICE, "FACTURA", pedido);
    }

    private void enviar(String routingKey, String tipo, Pedido pedido) {
        try {
            PedidoCommand command = new PedidoCommand(pedido.getId(), pedido.getUsuarioId(), pedido.getTotal(), tipo);
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT, routingKey, command);
            log.info("Comando {} publicado en RabbitMQ para pedidoId: {}", tipo, pedido.getId());
        } catch (Exception e) {
            log.warn("No se pudo publicar el comando {} del pedido {}: {}", tipo, pedido.getId(), e.getMessage());
        }
    }
}