# APIForge

APIForge is an API testing and automation platform. This milestone provides a PostgreSQL-backed Spring Boot API for managing saved requests and executing HTTP requests with SSRF protections.

## Requirements
- Java 17
- PostgreSQL
- Maven (or the included Maven wrapper)

## Configure and run
Create a PostgreSQL database named `apiforge`, then configure credentials before starting the backend:

```sh
export DB_URL='jdbc:postgresql://localhost:5432/apiforge'
export DB_USERNAME='postgres'
export DB_PASSWORD='your-local-password'
cd backend
./mvnw spring-boot:run
```

The server listens on port `8080` by default. `PORT`, `JPA_DDL_AUTO`, `JPA_SHOW_SQL`, and `JPA_FORMAT_SQL` can be set through environment variables. PostgreSQL is the only configured database.

## API endpoints
| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Health check |
| `POST` | `/api/requests` | Save an API request |
| `GET` | `/api/requests` | List saved requests |
| `GET` | `/api/requests/{id}` | Get one saved request |
| `PUT` | `/api/requests/{id}` | Replace a saved request |
| `DELETE` | `/api/requests/{id}` | Delete a saved request |
| `POST` | `/api/requests/{id}/execute` | Execute a saved request |
| `POST` | `/api/requests/execute` | Execute an unsaved request |

Requests support `GET`, `POST`, `PUT`, `PATCH`, and `DELETE`. Invalid payloads return `400`; missing records return `404`. Execution returns upstream status, headers, body, elapsed time, and a truncation flag. It enforces configurable timeouts and body limits, permits HTTP/HTTPS only, blocks local/private destinations, pins DNS resolution, and does not follow redirects.

## Build and tests
```sh
cd backend
./mvnw test
```

## Milestones
1. PostgreSQL backend foundation and request CRUD (complete)
2. External API execution and SSRF protections (complete)
3. Frontend and authentication (in progress)
