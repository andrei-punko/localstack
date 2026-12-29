# Example of LocalStack usage 

This setup allows running the backend locally with AWS beans enabled and AWS infrastructure emulated by LocalStack.

The repository is self-contained: it includes a small Spring Boot demo application (`localstack-demo`, Spring Boot 3.5 + Spring Cloud AWS 3 starters for S3, SQS and SES) that uses the LocalStack infrastructure started by Docker Compose.

## Quick way

Windows:

```bat
docker\1.start-db-container-n-localstack.bat
```

Linux/macOS:

```bash
chmod +x docker/1.start-db-container-n-localstack.sh docker/run-backend.sh docker/2.start-backend-vs-localstack.sh
docker/1.start-db-container-n-localstack.sh
```

## Non-quick way

### 1) Start infrastructure (DB + LocalStack)

From repository root:

```bash
docker compose -f docker/docker-compose.yml up -d --build db-andd3dfx-server localstack
```

On Windows you can use:

```bat
docker\1.start-db-container-n-localstack.bat
```

On Linux/macOS you can use:

```bash
chmod +x docker/1.start-db-container-n-localstack.sh
docker/1.start-db-container-n-localstack.sh
```

### 2) Start backend application with `localstack` profile

The backend application is a small Spring Boot demo (`localstack-demo`) that lives in this repository and uses the same `application-localstack.properties` as the LocalStack init script. It exposes REST endpoints for S3 documents, SQS queues and SES emails (see [Demo backend API](#demo-backend-api)).


If you need a clean rebuild before start (for example after branch switch), run:

```bash
./mvnw clean
```

Use Spring profile `localstack`:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=localstack
```

Or with JVM argument:

```bash
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Dspring.profiles.active=localstack"
```

On Windows from repository root you can use:

```bat
docker\2.start-backend-vs-localstack.bat
```

On Linux/macOS from repository root you can use:

```bash
chmod +x docker/run-backend.sh docker/2.start-backend-vs-localstack.sh
docker/2.start-backend-vs-localstack.sh
```

The script validates local DB readiness before backend startup:

- checks that `db-andd3dfx-server` container is running (hard check);
- if DB is not running, it prints a hint to start infrastructure with `docker\1.start-db-container-n-localstack.bat`.

## Notes

- `application-localstack.properties` is the source of AWS resource names both for Spring app and LocalStack bootstrap.
- This file is mounted into LocalStack container as `/etc/localstack/application-aws-resources.properties` (see `docker/docker-compose.yml`).
- Script `docker/localstack/init/10-create-resources.sh` reads `aws.document-bucket` from this config and creates S3 bucket with this exact name.
- The same script reads all properties matching `aws.*-queue` and auto-creates corresponding SQS queues.
- AWS clients are redirected to `http://localhost:4566`.
- LocalStack resources are initialized from the same `application-localstack.properties` file.
- Postgres data is stored in `docker/.data/db-andd3dfx-server` by default (ignored by git). To keep it elsewhere, set the `DOCKER_DB_DIR` environment variable to an absolute path before starting the containers (e.g. `set DOCKER_DB_DIR=C:\data\localstack` on Windows or `export DOCKER_DB_DIR=~/localstack-data` on Linux/macOS).

## Demo backend API

The demo application runs on port `8080`; the `localstack` profile is active by default (`spring.profiles.default=localstack`).

| Method | Path | Description |
|---|---|---|
| `GET` | `/actuator/health` | application health |
| `POST` | `/api/documents/{key}` (text/plain body) | upload a text document to the S3 bucket `aws.document-bucket` |
| `GET` | `/api/documents` | list document keys in the bucket |
| `GET` | `/api/documents/{key}` | download document content |
| `DELETE` | `/api/documents/{key}` | delete document |
| `GET` | `/api/queues` | queue key -> SQS queue name mapping (`something1`, `something2`, `send-mail`) |
| `POST` | `/api/queues/{queueKey}/messages` (text/plain body) | send a message to the SQS queue from the properties |
| `GET` | `/api/queues/{queueKey}/messages` | receive messages without deleting them (SQS hides them for the visibility timeout) |
| `POST` | `/api/queues/{queueKey}/consume` | receive messages and delete them from the queue |
| `POST` | `/api/emails` (JSON) | send an email via SES from `sender.email-address` |

Examples:

```bash
curl -X POST -H "Content-Type: text/plain" --data "Hello LocalStack" http://localhost:8080/api/documents/hello.txt
curl http://localhost:8080/api/documents
curl http://localhost:8080/api/documents/hello.txt

curl -X POST -H "Content-Type: text/plain" --data "job-1" http://localhost:8080/api/queues/something1/messages
curl http://localhost:8080/api/queues/something1/messages
curl -X POST http://localhost:8080/api/queues/something1/consume

curl -X POST -H "Content-Type: application/json" \
  -d '{"to":"user@example.com","subject":"LocalStack demo","body":"Hello from SES"}' \
  http://localhost:8080/api/emails
```

The application can also be started as a jar:

```bash
./mvnw -DskipTests package
java -jar target/localstack-demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=localstack
```

## Service checklists

- [S3 checklist](docker/localstack/S3-checklist.md)
- [SQS checklist](docker/localstack/SQS-checklist.md)
- [SES checklist](docker/localstack/SES-checklist.md)
