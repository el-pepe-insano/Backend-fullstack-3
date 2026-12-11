package com.GodOfGames.Pedidos.services;

import com.GodOfGames.Pedidos.dtos.PedidoRequestDTO;
import com.GodOfGames.Pedidos.dtos.PedidoResponseDTO;
import com.GodOfGames.Pedidos.dtos.ProductoClientDTO;
import com.GodOfGames.Pedidos.exceptions.ResourceNotFoundException;
import com.GodOfGames.Pedidos.messaging.PedidoCommandPublisher;
import com.GodOfGames.Pedidos.messaging.PedidoEventPublisher;
import com.GodOfGames.Pedidos.models.DetallePedido;
import com.GodOfGames.Pedidos.models.EstadoPedido;
import com.GodOfGames.Pedidos.models.Pedido;
import com.GodOfGames.Pedidos.repositories.PedidoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PedidoServiceImpl implements PedidoService {

    private final PedidoRepository pedidoRepository;
    private final WebClient webClient;

    // Opcional: si RabbitMQ no esta configurado, el pedido funciona igual
    @Autowired(required = false)
    private PedidoCommandPublisher commandPublisher;

    // Opcional: si Kafka no esta configurado, el pedido funciona igual
    @Autowired(required = false)
    private PedidoEventPublisher eventPublisher;

    @Value("${inventario.service.url:http://inventario-service:8082}")
    private String inventarioServiceUrl;

    @Override
    @Transactional
    public PedidoResponseDTO crearPedido(PedidoRequestDTO pedidoDTO, String usuarioId, String token) {
        Pedido pedido = Pedido.builder().usuarioId(usuarioId).fechaCreacion(LocalDateTime.now()).estado(EstadoPedido.PENDIENTE).build();
        BigDecimal total = BigDecimal.ZERO;
        for (PedidoRequestDTO.DetalleRequestDTO d : pedidoDTO.getDetalles()) {
            pedido.addDetalle(DetallePedido.builder().productoId(d.getProductoId()).cantidad(d.getCantidad()).precioUnitario(d.getPrecioUnitario()).claveJuego(null).build());
            total = total.add(d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())));
        }
        pedido.setTotal(total);
        Pedido guardado = pedidoRepository.save(pedido);
        if (commandPublisher != null) commandPublisher.publicarTicketCocina(guardado);
        if (eventPublisher != null) eventPublisher.publicar("PEDIDO_CREADO", guardado);
        return mapear(guardado);
    }

    @Override
    @Transactional
    public PedidoResponseDTO actualizarEstado(Long id, EstadoPedido nuevoEstado, String token) {
        Pedido pedido = pedidoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id));
        boolean pasaACompletado = nuevoEstado == EstadoPedido.COMPLETADO && pedido.getEstado() != EstadoPedido.COMPLETADO;
        if (pasaACompletado) {
            // Inventario no valida JWT: confia en los headers X-User-*, asi que se reenvia la identidad del usuario actual
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String userId = auth != null ? String.valueOf(auth.getName()) : "sistema";
            String userRole = auth != null
                    ? auth.getAuthorities().stream().findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("Cliente")
                    : "Cliente";
            for (DetallePedido detalle : pedido.getDetalles()) {
                try {
                    ProductoClientDTO p = webClient.post().uri(inventarioServiceUrl + "/api/productos/" + detalle.getProductoId() + "/reservar?cantidad=" + detalle.getCantidad()).header("Authorization", "Bearer " + token).header("X-User-Id", userId).header("X-User-Role", userRole).retrieve().bodyToMono(ProductoClientDTO.class).block();
                    if (p != null) detalle.setClaveJuego(p.getClaveJuego());
                } catch (Exception e) {
                    throw new RuntimeException("Error de stock en juego ID " + detalle.getProductoId());
                }
            }
        }
        boolean cambioEstado = pedido.getEstado() != nuevoEstado;
        pedido.setEstado(nuevoEstado);
        Pedido actualizado = pedidoRepository.save(pedido);
        if (pasaACompletado && commandPublisher != null) commandPublisher.publicarFactura(actualizado);
        if (cambioEstado && eventPublisher != null) eventPublisher.publicar("PEDIDO_" + nuevoEstado.name(), actualizado);
        return mapear(actualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoResponseDTO obtenerPedidoPorId(Long id) {
        return mapear(pedidoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerTodosLosPedidos() {
        return pedidoRepository.findAll().stream().map(this::mapear).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerPedidosPorUsuario(String usuarioId) {
        return pedidoRepository.findByUsuarioId(usuarioId).stream().map(this::mapear).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> obtenerHistorial(LocalDateTime desde, LocalDateTime hasta, EstadoPedido estado) {
        return pedidoRepository.findHistorial(desde, hasta, estado).stream().map(this::mapear).collect(Collectors.toList());
    }

    private PedidoResponseDTO mapear(Pedido pedido) {
        List<PedidoResponseDTO.DetalleResponseDTO> detalles = pedido.getDetalles().stream().map(d -> PedidoResponseDTO.DetalleResponseDTO.builder().id(d.getId()).productoId(d.getProductoId()).cantidad(d.getCantidad()).precioUnitario(d.getPrecioUnitario()).claveJuego(d.getClaveJuego()).build()).collect(Collectors.toList());
        return PedidoResponseDTO.builder().id(pedido.getId()).usuarioId(pedido.getUsuarioId()).fechaCreacion(pedido.getFechaCreacion()).estado(pedido.getEstado()).total(pedido.getTotal()).detalles(detalles).build();
    }
}