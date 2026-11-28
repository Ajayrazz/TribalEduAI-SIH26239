# Setup — Core API (`apps/api`)
**Stack:** Java 21 (Temurin), Spring Boot 4.2, Maven wrapper, PostgreSQL 17 + pgvector, Redis 8.

## Run tests
```bash
cd apps/api
./mvnw verify          # needs Docker running (Testcontainers starts pgvector + redis)
```
On macOS with several JDKs installed: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw verify`, or just `make test-api`.

## Run locally against the Compose dependencies
```bash
make up                                    # or start only: docker compose -f infra/docker-compose.yml --env-file .env up -d postgres redis object-storage ai-service
docker compose -f infra/docker-compose.yml --env-file .env stop api
cd apps/api && set -a && . ../../.env && set +a
DATABASE_URL=jdbc:postgresql://localhost:${POSTGRES_HOST_PORT}/tribaleduai \
OBJECT_STORAGE_ENDPOINT=http://localhost:${OBJECT_STORAGE_HOST_PORT} \
AI_SERVICE_URL=http://localhost:${AI_HOST_PORT} ./mvnw spring-boot:run
```
Or run `TestApiApplication` from the IDE, which starts throwaway Postgres and Redis containers.

## Layout
`in.tribaleduai.api.<module>` — one package per module (see SYSTEM-ARCHITECTURE.md). Put private code in `<module>.internal`.
Configuration: `src/main/resources/application.yml` (everything overridable by environment variables). Typed access: `AppProperties`.
Migrations: `src/main/resources/db/migration/V<yyyyMMddHHmmss>__<module>_<desc>.sql`.
API docs: http://localhost:8080/swagger-ui.html · contract: `docs/api/openapi.json`.
