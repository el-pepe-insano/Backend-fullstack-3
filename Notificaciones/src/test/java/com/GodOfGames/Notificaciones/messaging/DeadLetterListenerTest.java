package com.GodOfGames.Notificaciones.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class DeadLetterListenerTest {

    private final DeadLetterListener listener = new DeadLetterListener();

    @Test
    void handleDeadLetter_registraMensajeInvalidoSinLanzarExcepcion() {
        MessageProperties props = new MessageProperties();
        props.setHeader("x-first-death-queue", "q.cmd.email");
        props.setHeader("x-first-death-reason", "rejected");
        Message message = new Message("mensaje-invalido".getBytes(StandardCharsets.UTF_8), props);

        assertDoesNotThrow(() -> listener.handleDeadLetter(message));
    }

    @Test
    void handleDeadLetter_aceptaMensajeSinCabecerasDeMuerte() {
        Message message = new Message("{}".getBytes(StandardCharsets.UTF_8), new MessageProperties());

        assertDoesNotThrow(() -> listener.handleDeadLetter(message));
    }
}