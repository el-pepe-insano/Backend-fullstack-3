package com.GodOfGames.Administrador.controllers;

import com.GodOfGames.Administrador.services.RabbitAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** API de administracion de RabbitMQ: colas, exchanges y bindings. */
@RestController
@RequestMapping("/api/admin/rabbit")
public class RabbitAdminController {

    public record QueueRequest(String name, Boolean quorum, String deadLetterExchange, String deadLetterRoutingKey) { }

    public record ExchangeRequest(String name, String type, Boolean durable) { }

    public record BindingRequest(String destination, String destinationType, String exchange, String routingKey) { }

    private final RabbitAdminService service;

    public RabbitAdminController(RabbitAdminService service) {
        this.service = service;
    }

    @GetMapping("/queues")
    public List<Map<String, Object>> colas() {
        return service.listarColas();
    }

    @PostMapping("/queues")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearCola(@RequestBody QueueRequest req) {
        service.crearCola(req.name(), req.quorum() == null || req.quorum(), req.deadLetterExchange(), req.deadLetterRoutingKey());
        return Map.of("mensaje", "Cola creada", "name", req.name());
    }

    @DeleteMapping("/queues/{name}")
    public Map<String, Object> borrarCola(@PathVariable String name) {
        service.borrarCola(name);
        return Map.of("mensaje", "Cola eliminada", "name", name);
    }

    @GetMapping("/exchanges")
    public List<Map<String, Object>> exchanges() {
        return service.listarExchanges();
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearExchange(@RequestBody ExchangeRequest req) {
        service.crearExchange(req.name(), req.type(), req.durable() == null || req.durable());
        return Map.of("mensaje", "Exchange creado", "name", req.name());
    }

    @DeleteMapping("/exchanges/{name}")
    public Map<String, Object> borrarExchange(@PathVariable String name) {
        service.borrarExchange(name);
        return Map.of("mensaje", "Exchange eliminado", "name", name);
    }

    @GetMapping("/bindings")
    public List<Map<String, Object>> bindings() {
        return service.listarBindings();
    }

    @PostMapping("/bindings")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearBinding(@RequestBody BindingRequest req) {
        service.crearBinding(req.destination(), req.destinationType(), req.exchange(), req.routingKey());
        return Map.of("mensaje", "Binding creado");
    }

    @DeleteMapping("/bindings")
    public Map<String, Object> borrarBinding(@RequestBody BindingRequest req) {
        service.borrarBinding(req.destination(), req.destinationType(), req.exchange(), req.routingKey());
        return Map.of("mensaje", "Binding eliminado");
    }
}