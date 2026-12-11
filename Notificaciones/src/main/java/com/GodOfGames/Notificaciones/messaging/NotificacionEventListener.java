package com.GodOfGames.Notificaciones.messaging;

import com.GodOfGames.Notificaciones.config.RabbitMQConfig;
import com.GodOfGames.Notificaciones.services.NotificacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor de comandos RabbitMQ. Si un metodo lanza una excepcion se reintenta (ver application.properties)
 * y, agotados los reintentos, el mensaje pasa a la DLQ de su cola.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificacionEventListener {

    private final NotificacionService notificacionService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_EMAIL)
    public void handleRecuperacion(RecuperacionEvent event) {
        log.info("Evento recuperacion recibido para: {}", event.getCorreo());
        notificacionService.enviarCodigoRecuperacion(event.getCorreo(), event.getNombre());
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_KITCHEN)
    public void handleTicketCocina(PedidoCommand command) {
        log.info("TICKET DE COCINA generado para pedidoId: {} (usuario {}, total {})",
                command.getPedidoId(), command.getUsuarioId(), command.getTotal());
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_INVOICE)
    public void handleFactura(PedidoCommand command) {
        log.info("FACTURA generada para pedidoId: {} (usuario {}, total {})",
                command.getPedidoId(), command.getUsuarioId(), command.getTotal());
    }
}