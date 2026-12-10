package com.GodOfGames.Administrador.services;

import com.GodOfGames.Administrador.exceptions.AdminOperationException;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Administracion de topics de Kafka: listar, describir, crear, cambiar configuracion/particiones y borrar. */
@Service
public class KafkaAdminService {

    private final Admin admin;

    public KafkaAdminService(Admin admin) {
        this.admin = admin;
    }

    public List<String> listarTopics() {
        List<String> nombres = new ArrayList<>(await(admin.listTopics().names()));
        Collections.sort(nombres);
        return nombres;
    }

    public Map<String, Object> describirTopic(String nombre) {
        TopicDescription desc = await(admin.describeTopics(List.of(nombre)).allTopicNames()).get(nombre);
        if (desc == null) throw new AdminOperationException(404, "Topic no encontrado: " + nombre);

        List<Map<String, Object>> particiones = new ArrayList<>();
        for (TopicPartitionInfo p : desc.partitions()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("particion", p.partition());
            m.put("lider", p.leader() == null ? null : p.leader().id());
            m.put("replicas", p.replicas().stream().map(n -> n.id()).toList());
            m.put("isr", p.isr().stream().map(n -> n.id()).toList());
            particiones.add(m);
        }

        ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        Config config = await(admin.describeConfigs(List.of(recurso)).all()).get(recurso);
        Map<String, String> configuracion = new TreeMap<>();
        if (config != null) {
            config.entries().stream().filter(e -> !e.isDefault()).forEach(e -> configuracion.put(e.name(), e.value()));
        }

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("nombre", nombre);
        resultado.put("particiones", particiones);
        resultado.put("configuracion", configuracion);
        return resultado;
    }

    public void crearTopic(String nombre, int particiones, short replicas, Map<String, String> configs) {
        if (nombre == null || nombre.isBlank()) throw new AdminOperationException(400, "El nombre del topic es obligatorio");
        if (particiones < 1 || replicas < 1) throw new AdminOperationException(400, "Particiones y replicas deben ser >= 1");
        NewTopic topic = new NewTopic(nombre, particiones, replicas);
        if (configs != null && !configs.isEmpty()) topic.configs(configs);
        await(admin.createTopics(List.of(topic)).all());
    }

    public void actualizarConfiguracion(String nombre, Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) throw new AdminOperationException(400, "Debe indicar al menos una configuracion");
        ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        List<AlterConfigOp> ops = configs.entrySet().stream()
                .map(e -> new AlterConfigOp(new ConfigEntry(e.getKey(), e.getValue()), AlterConfigOp.OpType.SET))
                .toList();
        await(admin.incrementalAlterConfigs(Map.of(recurso, ops)).all());
    }

    public void aumentarParticiones(String nombre, int total) {
        if (total < 1) throw new AdminOperationException(400, "El total de particiones debe ser >= 1");
        await(admin.createPartitions(Map.of(nombre, NewPartitions.increaseTo(total))).all());
    }

    public void borrarTopic(String nombre) {
        await(admin.deleteTopics(List.of(nombre)).all());
    }

    private <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AdminOperationException(503, "Operacion interrumpida");
        } catch (TimeoutException e) {
            throw new AdminOperationException(504, "Kafka no respondio a tiempo");
        } catch (ExecutionException e) {
            throw traducir(e.getCause());
        }
    }

    static AdminOperationException traducir(Throwable causa) {
        if (causa instanceof TopicExistsException) return new AdminOperationException(409, "El topic ya existe");
        if (causa instanceof UnknownTopicOrPartitionException) return new AdminOperationException(404, "Topic no encontrado");
        if (causa instanceof InvalidTopicException || causa instanceof InvalidReplicationFactorException
                || causa instanceof InvalidPartitionsException || causa instanceof InvalidConfigurationException
                || causa instanceof InvalidRequestException) {
            return new AdminOperationException(400, causa.getMessage());
        }
        return new AdminOperationException(500, String.valueOf(causa == null ? "Error de Kafka" : causa.getMessage()));
    }
}