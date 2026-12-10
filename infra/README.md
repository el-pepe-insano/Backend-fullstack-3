# Infraestructura de mensajeria (Docker Compose)

Todos los compose comparten la red `godofgames-net`. Se crea una sola vez:

```
docker network create godofgames-net
```

| Archivo | Que levanta |
|---|---|
| `infra/kafka/docker-compose.yml` | 3 nodos Zookeeper + 3 brokers Kafka + Kafka UI (http://localhost:8090) |
| `infra/mq/docker-compose.yml` | Cluster RabbitMQ de 3 nodos + panel de administracion (http://localhost:15672) |
| `docker-compose.yml` (raiz) | Postgres, Mailpit y los microservicios |

Orden de arranque: primero Kafka y RabbitMQ, luego las aplicaciones.

```
docker compose -f infra/kafka/docker-compose.yml up -d
docker compose -f infra/mq/docker-compose.yml up -d
docker compose up -d --build
```

Los topics se crean desde cada microservicio (beans `NewTopic` en `KafkaConfig`) con 3 particiones y replicacion 3.

## Reparto de la mensajeria

- **RabbitMQ (comandos):** exchanges `cmd.direct`, `cmd.topic` y `cmd.dead.dlx`; colas `q.cmd.email`, `q.cmd.kitchen`, `q.cmd.invoice`, cada una con su DLQ (`*.dlq`). Usuarios publica `email.send`; Pedidos publica `kitchen.ticket` e `invoice.gen`; Notificaciones consume y registra en el log los mensajes de las DLQ.
- **Kafka (eventos):** topics de pedidos y stock, con 3 particiones y replicacion 3.