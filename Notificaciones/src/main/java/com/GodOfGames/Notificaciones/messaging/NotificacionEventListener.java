package com.GodOfGames.Notificaciones.messaging;

import com.GodOfGames.Notificaciones.config.KafkaConfig;
import com.GodOfGames.Notificaciones.services.NotificacionService;
import org.springframework.kafka.annotation.KafkaListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "kafka.listeners.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class NotificacionEventListener {

    private final NotificacionService notificacionService;

    @KafkaListener(topics = KafkaConfig.TOPIC_RECUPERACION)
    public void handleRecuperacion(RecuperacionEvent event) {
        log.info("Evento recuperacion recibido para: {}", event.getCorreo());
        notificacionService.enviarCodigoRecuperacion(event.getCorreo(), event.getNombre());
    }
}