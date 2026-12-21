# StreamForge

An event-driven, Netflix-style video-streaming backend built as a set of Spring Boot microservices:
secure API gateway, Kafka playback pipeline, GraphQL (Netflix DGS), a retrieval-augmented (RAG) AI assistant,
S3 artwork storage, and a Kubernetes deployment with canary rollouts, policy-as-code and observability.

Java 21 · Spring Boot 3.3 · Spring Cloud Gateway · Kafka · PostgreSQL · Netflix DGS · Resilience4j · AWS S3 ·
Docker · Kubernetes/Kustomize · Argo Rollouts · OPA · Prometheus/Grafana · Gatling

## Architecture

```mermaid
flowchart LR
    client(["Client / Java SDK"]) -->|"JWT"| gw["api-gateway :8080<br/>JWT auth + circuit breakers"]
    gw --> catalog["catalog-service :8081<br/>REST, JPA, S3 artwork"]
    gw --> playback["playback-service :8082<br/>Kafka producer + consumer"]
    gw --> graphql["graphql-service :8083<br/>Netflix DGS"]
    gw --> assistant["assistant-service :8084<br/>RAG assistant"]
    catalog --> pg[("PostgreSQL")]
    catalog --> s3[("S3 / MinIO")]
    playback --> pg
    playback <--> kafka{{"Kafka + dead-letter topic"}}
    graphql --> catalog
    graphql --> playback
    assistant --> catalog
    assistant -. "optional" .-> claude["Claude API"]
```

| Module | Port | What it does |
|---|---|---|
| `api-gateway` | 8080 | Single entry point. Issues and validates JWTs, role-based access (only admins can write), per-route circuit breakers with a clean 503 fallback. |
| `catalog-service` | 8081 | Titles CRUD with Spring Data JPA. Artwork upload to S3 with content sniffing and presigned download URLs. |
| `playback-service` | 8082 | Ingests playback events into Kafka (keyed by user for ordering) and stores watch history. Idempotent consumer, retries, dead-letter topic. |
| `graphql-service` | 8083 | GraphQL API over catalog and playback. A batched DataLoader removes the N+1 problem. |
| `assistant-service` | 8084 | RAG: embeds the catalog, retrieves the closest titles by cosine similarity, and answers locally or with Claude. |
| `streamforge-sdk` | - | Java client library: lazy login, automatic token refresh, REST and GraphQL helpers. |
| `load-tests` | - | Gatling simulation driving the whole stack through the gateway. |

## Design decisions worth knowing

- **Delivery guarantees.** Kafka is at-least-once, so the consumer deduplicates on `eventId`. Malformed events are not retried (they can never succeed) and go straight to `playback-events.DLT`; transient failures such as a database outage are retried three times first.
- **Fail fast, degrade gracefully.** Each gateway route has a circuit breaker; the AI assistant has a longer time budget because it may call an external LLM. If the LLM call fails the assistant falls back to a local extractive answer instead of returning an error.
- **The assistant works with no API key.** The default embedder is a local, deterministic feature-hashing model and the default answer writer is extractive. Set `ASSISTANT_LLM_PROVIDER=anthropic` and `ANTHROPIC_API_KEY` to have Claude write the answers. Retrieved catalog text is escaped and sent to the model as data, not instructions.
- **Secure by default.** JWT (HS256) at the edge, admin-only writes, content sniffing on uploads (the declared type is not trusted), non-root containers with a read-only filesystem, and no secrets in Git.
- **Policy as code.** Production manifests must pass OPA/Rego rules: no `:latest` tags, resource limits, non-root, read-only root filesystem, no privilege escalation, health probes.

## Run it

### 1. From your IDE (lightest)

```bash
docker compose up -d            # Postgres + Kafka only
```

Run `CatalogApplication`, `PlaybackApplication`, `GraphqlApplication`, `AssistantApplication` and `GatewayApplication` from your IDE, then:

```bash
# log in (demo users: admin/admin123 can write, viewer/viewer123 is read-only)
TOKEN=$(curl -s localhost:8080/auth/login -H 'Content-Type: application/json' \
        -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)

curl -s localhost:8080/api/v1/titles -H "Authorization: Bearer $TOKEN"

curl -s localhost:8080/graphql -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"query":"{ titles { id name genre releaseYear } }"}'

curl -s localhost:8080/api/v1/assistant/ask -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"question":"Recommend something about space"}'
```

On Windows, `scripts/seed-demo-data.ps1` adds demo titles through the gateway.

Optional: Prometheus + Grafana watching the services you started in the IDE.

```bash
docker compose -f docker-compose.observability.yml up -d   # Grafana http://localhost:3000 (admin/admin)
```

### 2. The whole platform in containers

```bash
docker compose -f docker-compose.platform.yml up --build
```

Starts every service, Postgres, Kafka, MinIO (S3-compatible storage), Prometheus and Grafana. It needs about 3.5 GB of free RAM.

Artwork upload (the bucket is created automatically in MinIO):

```bash
curl -X PUT localhost:8080/api/v1/titles/<title-id>/artwork \
     -H "Authorization: Bearer $TOKEN" -H 'Content-Type: image/png' --data-binary @poster.png
```

### 3. Kubernetes

`deploy/k8s` is a Kustomize base with two overlays.

- `overlays/dev`: single replicas plus in-cluster Postgres and Kafka, with throwaway credentials.
- `overlays/prod`: expects managed Postgres, Kafka and S3. The gateway is an Argo Rollouts canary (25%, then 50%, then 100%) with an HPA, PodDisruptionBudgets, TLS ingress and an IAM role for S3 (IRSA). The Secret is created outside Git. Hostnames, ARNs and the bucket name in this overlay are **examples to replace**.

```bash
kubectl apply -k deploy/k8s/overlays/dev
```

## Tests and checks

| Check | Count | Command |
|---|---|---|
| JUnit unit tests (catalog 9, playback 6, gateway 7, graphql 3, assistant 17, sdk 7) | 49 | `mvn verify` |
| OPA/Rego policy unit tests | 13 | `conftest verify --policy deploy/policy` |
| Kubernetes manifests: schema + policy validation (both overlays) | 24 resources each | `bash deploy/scripts/validate.sh` |
| Dockerfile lint, compose file validation | - | `hadolint Dockerfile` |

CI (`.github/workflows/ci.yml`, plus a `Jenkinsfile`) runs the unit tests, the deployment validation, and builds the gateway image.

Load test (the stack and some titles must be running first):

```bash
docker run --rm -v "$PWD/load-tests:/work" -w /work -e BASE_URL=http://host.docker.internal:8080 \
       maven:3.9-eclipse-temurin-21 mvn -B -ntp gatling:test
```

## Known limitations

Stated plainly, because they matter:

- **The local embedder matches words, not meaning.** "cooking show" finds "cooking competition" but not "culinary". Real semantic search means swapping in a neural embedding model behind `EmbeddingClient`.
- **The vector index is in memory and brute force.** Fine for thousands of titles; use pgvector or a vector database beyond that.
- **Demo users live in memory** (`DemoUserStore`). A real deployment needs a user database or an identity provider.
- **Backends trust the gateway.** There is no service-to-service authentication yet; in a cluster this would be network policies or mutual TLS.
- **Database schema is managed with `ddl-auto: update`.** Flyway migrations are the next step.
- **The Kubernetes manifests have been validated statically** (render, schema, policy) but not yet run on a live cluster, and the Gatling simulation and S3 integration have been written but not yet run against real infrastructure.
