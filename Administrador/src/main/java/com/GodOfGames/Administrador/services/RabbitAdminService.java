package com.GodOfGames.Administrador.services;

import com.GodOfGames.Administrador.exceptions.AdminOperationException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.*;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.*;

/**
 * Administracion de RabbitMQ: crear/borrar colas, exchanges y bindings (por AMQP) y listarlos
 * (por la API de management).
 */
@Service
public class RabbitAdminService {

    private static final ParameterizedTypeReference<List<Map<String, Object>>> LISTA =
            new ParameterizedTypeReference<>() { };

    private final AmqpAdmin amqpAdmin;
    private final RestClient management;

    public RabbitAdminService(AmqpAdmin amqpAdmin, RestClient rabbitManagementClient) {
        this.amqpAdmin = amqpAdmin;
        this.management = rabbitManagementClient;
    }

    // ---------- crear / borrar ----------

    public void crearCola(String nombre, boolean quorum, String dlx, String dlRoutingKey) {
        requerido(nombre, "El nombre de la cola");
        QueueBuilder qb = QueueBuilder.durable(nombre);
        if (quorum) qb.quorum();
        if (dlx != null && !dlx.isBlank()) qb.deadLetterExchange(dlx);
        if (dlRoutingKey != null && !dlRoutingKey.isBlank()) qb.deadLetterRoutingKey(dlRoutingKey);
        ejecutarVoid(() -> amqpAdmin.declareQueue(qb.build()));
    }

    public boolean borrarCola(String nombre) {
        requerido(nombre, "El nombre de la cola");
        return ejecutar(() -> amqpAdmin.deleteQueue(nombre));
    }

    public void crearExchange(String nombre, String tipo, boolean durable) {
        requerido(nombre, "El nombre del exchange");
        Exchange exchange = switch (tipo == null ? "" : tipo.toLowerCase()) {
            case "direct" -> new DirectExchange(nombre, durable, false);
            case "topic" -> new TopicExchange(nombre, durable, false);
            case "fanout" -> new FanoutExchange(nombre, durable, false);
            case "headers" -> new HeadersExchange(nombre, durable, false);
            default -> throw new AdminOperationException(400, "Tipo de exchange invalido (direct, topic, fanout, headers)");
        };
        ejecutarVoid(() -> amqpAdmin.declareExchange(exchange));
    }

    public boolean borrarExchange(String nombre) {
        requerido(nombre, "El nombre del exchange");
        return ejecutar(() -> amqpAdmin.deleteExchange(nombre));
    }

    public void crearBinding(String destino, String tipoDestino, String exchange, String routingKey) {
        ejecutarVoid(() -> amqpAdmin.declareBinding(binding(destino, tipoDestino, exchange, routingKey)));
    }

    public void borrarBinding(String destino, String tipoDestino, String exchange, String routingKey) {
        Binding b = binding(destino, tipoDestino, exchange, routingKey);
        ejecutarVoid(() -> amqpAdmin.removeBinding(b));
    }

    private Binding binding(String destino, String tipoDestino, String exchange, String routingKey) {
        requerido(destino, "El destino");
        requerido(exchange, "El exchange");
        Binding.DestinationType tipo = "EXCHANGE".equalsIgnoreCase(tipoDestino)
                ? Binding.DestinationType.EXCHANGE : Binding.DestinationType.QUEUE;
        return new Binding(destino, tipo, exchange, routingKey == null ? "" : routingKey, null);
    }

    // ---------- listar (API de management) ----------

    public List<Map<String, Object>> listarColas() {
        return proyectar(leer("/api/queues/{vhost}"), "name", "type", "durable", "state", "messages", "consumers");
    }

    public List<Map<String, Object>> listarExchanges() {
        List<Map<String, Object>> todos = proyectar(leer("/api/exchanges/{vhost}"), "name", "type", "durable");
        todos.removeIf(m -> m.get("name") == null || String.valueOf(m.get("name")).isEmpty());
        return todos;
    }

    public List<Map<String, Object>> listarBindings() {
        List<Map<String, Object>> todos = proyectar(leer("/api/bindings/{vhost}"),
                "source", "destination", "destination_type", "routing_key");
        todos.removeIf(m -> m.get("source") == null || String.valueOf(m.get("source")).isEmpty());
        return todos;
    }

    private List<Map<String, Object>> leer(String uri) {
        try {
            List<Map<String, Object>> r = management.get().uri(uri, "/").retrieve().body(LISTA);
            return r == null ? List.of() : r;
        } catch (RestClientException e) {
            throw new AdminOperationException(502, "No se pudo consultar la API de management de RabbitMQ: " + e.getMessage());
        }
    }

    private List<Map<String, Object>> proyectar(List<Map<String, Object>> origen, String... campos) {
        List<Map<String, Object>> salida = new ArrayList<>();
        for (Map<String, Object> o : origen) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : campos) m.put(c, o.get(c));
            salida.add(m);
        }
        return salida;
    }

    // ---------- utilidades ----------

    private void requerido(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new AdminOperationException(400, campo + " es obligatorio");
    }

    private void ejecutarVoid(Runnable accion) {
        ejecutar(() -> {
            accion.run();
            return true;
        });
    }

    private <T> T ejecutar(java.util.function.Supplier<T> accion) {
        try {
            return accion.get();
        } catch (AmqpException e) {
            String causa = String.valueOf(e.getMessage());
            if (causa.contains("PRECONDITION_FAILED") || (e.getCause() != null && String.valueOf(e.getCause().getMessage()).contains("PRECONDITION_FAILED"))) {
                throw new AdminOperationException(409, "El recurso ya existe con otra configuracion");
            }
            throw new AdminOperationException(502, "Error de RabbitMQ: " + causa);
        }
    }
}