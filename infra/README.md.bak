# Infraestructura de mensajeria (Docker Compose)

Todos los compose comparten la red `godofgames-net`. Se crea una sola vez:

```
docker network create godofgames-net
```

| Archivo | Que levanta |
|---|---|
| `infra/kafka/docker-compose.yml` | 3 nodos Zookeeper + 3 brokers Kafka + Kafka UI (http://localhost:8090) |
| `docker-compose.yml` (raiz) | Postgres, Mailpit y los microservicios |

Orden de arranque: primero Kafka, luego las aplicaciones.

```
docker compose -f infra/kafka/docker-compose.yml up -d
docker compose up -d --build
```

Los topics se crean desde cada microservicio (beans `NewTopic` en `KafkaConfig`) con 3 particiones y replicacion 3.