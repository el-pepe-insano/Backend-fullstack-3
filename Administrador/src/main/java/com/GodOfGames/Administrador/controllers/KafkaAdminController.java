package com.GodOfGames.Administrador.controllers;

import com.GodOfGames.Administrador.services.KafkaAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** API de administracion de topics de Kafka. */
@RestController
@RequestMapping("/api/admin/kafka/topics")
public class KafkaAdminController {

    public record TopicRequest(String name, Integer partitions, Short replicationFactor, Map<String, String> configs) { }

    public record ConfigRequest(Map<String, String> configs) { }

    public record PartitionsRequest(Integer total) { }

    private final KafkaAdminService service;

    public KafkaAdminController(KafkaAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<String> listar() {
        return service.listarTopics();
    }

    @GetMapping("/{name}")
    public Map<String, Object> describir(@PathVariable String name) {
        return service.describirTopic(name);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody TopicRequest req) {
        int particiones = req.partitions() == null ? 3 : req.partitions();
        short replicas = req.replicationFactor() == null ? 3 : req.replicationFactor();
        service.crearTopic(req.name(), particiones, replicas, req.configs());
        return Map.of("mensaje", "Topic creado", "name", req.name());
    }

    @PutMapping("/{name}/config")
    public Map<String, Object> configurar(@PathVariable String name, @RequestBody ConfigRequest req) {
        service.actualizarConfiguracion(name, req.configs());
        return Map.of("mensaje", "Configuracion actualizada", "name", name);
    }

    @PutMapping("/{name}/partitions")
    public Map<String, Object> particiones(@PathVariable String name, @RequestBody PartitionsRequest req) {
        service.aumentarParticiones(name, req.total() == null ? 0 : req.total());
        return Map.of("mensaje", "Particiones aumentadas", "name", name);
    }

    @DeleteMapping("/{name}")
    public Map<String, Object> borrar(@PathVariable String name) {
        service.borrarTopic(name);
        return Map.of("mensaje", "Topic eliminado", "name", name);
    }
}