package com.GodOfGames.Administrador;

import com.GodOfGames.Administrador.exceptions.AdminOperationException;
import com.GodOfGames.Administrador.services.RabbitAdminService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.*;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RabbitAdminServiceTest {

    private final AmqpAdmin amqp = mock(AmqpAdmin.class);
    private final RabbitAdminService service = new RabbitAdminService(amqp, RestClient.create("http://localhost:1"));

    @Test
    void creaColaQuorumConDlx() {
        service.crearCola("q.test", true, "cmd.dead.dlx", "q.test.dlq");
        ArgumentCaptor<Queue> captor = ArgumentCaptor.forClass(Queue.class);
        verify(amqp).declareQueue(captor.capture());
        Queue q = captor.getValue();
        assertEquals("q.test", q.getName());
        assertEquals("quorum", q.getArguments().get("x-queue-type"));
        assertEquals("cmd.dead.dlx", q.getArguments().get("x-dead-letter-exchange"));
    }

    @Test
    void creaExchangesDeCadaTipo() {
        for (String tipo : new String[]{"direct", "topic", "fanout", "headers"}) {
            service.crearExchange("ex." + tipo, tipo, true);
        }
        verify(amqp, times(4)).declareExchange(any(Exchange.class));
    }

    @Test
    void tipoDeExchangeInvalidoDa400() {
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.crearExchange("x", "raro", true)).getStatus());
    }

    @Test
    void creaYBorraBinding() {
        service.crearBinding("q.test", "QUEUE", "cmd.direct", "test.key");
        service.borrarBinding("q.test", "QUEUE", "cmd.direct", "test.key");
        ArgumentCaptor<Binding> captor = ArgumentCaptor.forClass(Binding.class);
        verify(amqp).declareBinding(captor.capture());
        assertEquals("test.key", captor.getValue().getRoutingKey());
        verify(amqp).removeBinding(any(Binding.class));
    }

    @Test
    void borraColaYExchange() {
        when(amqp.deleteQueue("q.test")).thenReturn(true);
        when(amqp.deleteExchange("ex.test")).thenReturn(true);
        assertTrue(service.borrarCola("q.test"));
        assertTrue(service.borrarExchange("ex.test"));
    }

    @Test
    void conflictoDeConfiguracionDa409() {
        doThrow(new AmqpException("PRECONDITION_FAILED - inequivalent arg")).when(amqp).declareQueue(any(Queue.class));
        assertEquals(409, assertThrows(AdminOperationException.class, () -> service.crearCola("q", true, null, null)).getStatus());
    }

    @Test
    void otrosErroresDeRabbitDan502() {
        doThrow(new AmqpException("sin conexion")).when(amqp).declareQueue(any(Queue.class));
        assertEquals(502, assertThrows(AdminOperationException.class, () -> service.crearCola("q", false, null, null)).getStatus());
    }

    @Test
    void sinManagementDa502AlListar() {
        assertEquals(502, assertThrows(AdminOperationException.class, service::listarColas).getStatus());
    }

    @Test
    void nombreVacioDa400() {
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.crearCola("", true, null, null)).getStatus());
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.crearBinding("", "QUEUE", "e", "k")).getStatus());
    }
}