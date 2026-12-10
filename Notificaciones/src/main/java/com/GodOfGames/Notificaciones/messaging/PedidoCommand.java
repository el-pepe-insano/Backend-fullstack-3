package com.GodOfGames.Notificaciones.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Comando de pedido (ticket de cocina o factura) enviado por RabbitMQ. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PedidoCommand {
    private Long pedidoId;
    private String usuarioId;
    private BigDecimal total;
    private String tipo;
}