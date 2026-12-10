package com.GodOfGames.Notificaciones.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Evento de dominio comun que Pedidos publica en "orders.events" y "audit.timeline".
 * Tipos: PEDIDO_CREADO, PEDIDO_COMPLETADO, PEDIDO_CANCELADO, PEDIDO_PENDIENTE.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DomainEvent {
    private String eventId;
    private String type;
    private Long pedidoId;
    private String usuarioId;
    private String estado;
    private BigDecimal total;
    private String timestamp;
    private String source;
}