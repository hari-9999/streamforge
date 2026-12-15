# StreamForge – AI-Powered Video Streaming Backend

Event-driven, cloud-native streaming backend (Netflix-style) built with Java 21, Spring Boot, Kafka and PostgreSQL.
Later phases add an API gateway, GraphQL (Netflix DGS), JWT security, a RAG-based AI assistant, Docker/Kubernetes on AWS and observability.

## Run (Phase 1)
```bash
docker compose up -d
mvn -pl catalog-service spring-boot:run     # terminal 1  (port 8081)
mvn -pl playback-service spring-boot:run    # terminal 2  (port 8082)
```

## Try it
```bash
# add a title
curl -X POST localhost:8081/api/v1/titles -H 'Content-Type: application/json' \
  -d '{"name":"Dark Matter","description":"Sci-fi thriller","genre":"Sci-Fi","releaseYear":2024}'

# send a playback event (use any UUIDs)
curl -X POST localhost:8082/api/v1/playback/events -H 'Content-Type: application/json' -d '{
  "eventId":"11111111-1111-1111-1111-111111111111",
  "userId":"22222222-2222-2222-2222-222222222222",
  "titleId":"33333333-3333-3333-3333-333333333333",
  "type":"PLAY","positionSeconds":0,"occurredAt":"2026-12-14T10:00:00Z"}'

# read watch history (send the same eventId twice: only one row is stored)
curl localhost:8082/api/v1/history/22222222-2222-2222-2222-222222222222
```
