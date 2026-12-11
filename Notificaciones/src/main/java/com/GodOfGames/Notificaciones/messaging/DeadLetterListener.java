package com.GodOfGames.Notificaciones.messaging;

import com.GodOfGames.Notificaciones.config.RabbitDlqConfig;
import com.GodOfGames.Notificaciones.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Lee las Dead Letter Queues y registra en el log los mensajes que no pudieron entregarse
 * (rechazados tras los reintentos o imposibles de convertir).
 */
@Component
@Slf4j
public class DeadLetterListener {

    @RabbitListener(queues = {RabbitMQConfig.DLQ_EMAIL, RabbitMQConfig.DLQ_KITCHEN, RabbitMQConfig.DLQ_INVOICE},
            containerFactory = RabbitDlqConfig.DLQ_FACTORY)
    public void handleDeadLetter(Message message) {
        MessageProperties props = message.getMessageProperties();
        log.error("[DLQ] Mensaje no entregado. colaOrigen={}, razon={}, mensaje={}",
                props.getHeaders().get("x-first-death-queue"),
                props.getHeaders().get("x-first-death-reason"),
                new String(message.getBody(), StandardCharsets.UTF_8));
    }
}