package com.GodOfGames.Pedidos;

import com.GodOfGames.Pedidos.messaging.DomainEvent;
import com.GodOfGames.Pedidos.messaging.PedidoEventPublisher;
import com.GodOfGames.Pedidos.models.EstadoPedido;
import com.GodOfGames.Pedidos.models.Pedido;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PedidoEventPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> template = mock(KafkaTemplate.class);
    private final PedidoEventPublisher publisher = new PedidoEventPublisher(template);

    private Pedido pedido() {
        return Pedido.builder().id(7L).usuarioId("u1").estado(EstadoPedido.PENDIENTE).total(new BigDecimal("100")).build();
    }

    @Test
    void publicaEnOrdersEventsYAuditTimeline() {
        publisher.publicar("PEDIDO_CREADO", pedido());
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(template).send(eq("orders.events"), eq("7"), captor.capture());
        verify(template).send(eq("audit.timeline"), eq("7"), any(Object.class));
        DomainEvent e = (DomainEvent) captor.getValue();
        assertEquals("PEDIDO_CREADO", e.getType());
        assertEquals("PENDIENTE", e.getEstado());
        assertEquals("pedidos-service", e.getSource());
    }

    @Test
    void siKafkaFallaNoLanzaExcepcion() {
        when(template.send(anyString(), anyString(), any(Object.class))).thenThrow(new RuntimeException("sin broker"));
        publisher.publicar("PEDIDO_CREADO", pedido());
    }
}