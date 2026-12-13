# APIForge

APIForge is a modular API testing and automation platform. The repository currently contains a Spring Boot backend with PostgreSQL-backed user accounts and saved API requests, an outbound request executor, and a React frontend.

## Current milestone: cloud deployment and interview documentation

The backend is a Java 17 / Spring Boot application backed by PostgreSQL. Saved requests can be created, listed, retrieved, updated, and deleted through REST endpoints. Saved requests and unsaved builder requests can be executed against public HTTP/HTTPS APIs. Request payloads are validated, timestamps are recorded, and API errors use a consistent JSON shape.

### Requirements

- Java 17
- PostgreSQL
- Maven (or the included Maven wrapper)
- Node.js 20.19+ or 22.12+ and npm for the frontend

### Configure and run

Create a PostgreSQL database named `apiforge`, then configure credentials in the shell before starting the backend:

```sh
export DB_URL='jdbc:postgresql://localhost:5432/apiforge'
export DB_USERNAME='postgres'
export DB_PASSWORD='your-local-password'
export JWT_SECRET="$(openssl rand -base64 32)"
cd backend
./mvnw spring-boot:run
```

The server listens on port `8080` by default. `PORT`, `JPA_DDL_AUTO`, `JPA_SHOW_SQL`, and `JPA_FORMAT_SQL` can also be set through environment variables. The default schema setting is `update` for local development; set `JPA_DDL_AUTO=validate` when running against a managed schema.

`JWT_SECRET` is required and must be a Base64 value that decodes to at least 32 random bytes. Access tokens expire after 60 minutes by default; override this with `JWT_ACCESS_TOKEN_MINUTES`. Registration requires a password of at least 12 characters. Passwords are stored as BCrypt hashes. The browser keeps the access token in memory and asks the user to sign in again after a page reload.

In a second terminal, start the React frontend:

```sh
cd frontend
npm install
npm run dev
```

Vite serves the app on port `5173` and proxies `/api` to `http://localhost:8080`. Set `API_PROXY_TARGET` when the backend runs elsewhere. For production, set `VITE_API_BASE_URL` to the backend API base path before building.

### Run the full stack with Docker Compose

Install Docker with the Compose plugin. Copy `.env.example` to `.env`, set a private PostgreSQL password, and set `JWT_SECRET` to the output of `openssl rand -base64 32`. Then run:

```sh
docker compose up --build
```

Open `http://localhost:3000`. Compose starts the React/Nginx frontend, Spring Boot API, PostgreSQL, Redis, and a single-node Kafka broker. PostgreSQL data, Redis data, and Kafka logs use named volumes. Stop the stack with `docker compose down`; remove persisted data only with `docker compose down -v`. Kafka is available to host tools at `localhost:29092`; application containers use `kafka:9092`. PostgreSQL and Redis are kept on the private Compose network.

### API endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Health check |
| `POST` | `/api/requests` | Save an API request |
| `GET` | `/api/requests` | List saved requests |
| `GET` | `/api/requests/{id}` | Get one saved request |
| `PUT` | `/api/requests/{id}` | Replace a saved request |
| `DELETE` | `/api/requests/{id}` | Delete a saved request |
| `POST` | `/api/requests/{id}/execute` | Execute a saved request |
| `POST` | `/api/requests/execute` | Execute an unsaved request without persisting it |
| `POST` | `/api/auth/register` | Create an account and return a JWT |
| `POST` | `/api/auth/login` | Verify credentials and return a JWT |
| `GET` / `POST` | `/api/collections` | List or create collections |
| `GET` / `PUT` / `DELETE` | `/api/collections/{id}` | Read, update, or delete a collection |
| `POST` / `DELETE` | `/api/collections/{id}/requests/{requestId}` | Add or remove a saved request |
| `PUT` | `/api/collections/{id}/requests/order` | Set collection execution order |
| `POST` | `/api/collections/{id}/execute` | Execute the collection in order |
| `GET` | `/api/executions?limit=50` | List recent executions (1–100) |
| `GET` / `DELETE` | `/api/executions/{id}` | Read or delete one execution record |
| `POST` | `/api/async-executions/requests/{requestId}` | Queue a saved request for Kafka execution (returns `202` and a job ID) |
| `GET` | `/api/async-executions/{jobId}` | Poll async job status and completed result |
| `GET` | `/api/requests/{id}/executions` | List history for a saved request |
| `GET` / `POST` | `/api/schedules` | List or schedule a saved request |
| `PUT` / `DELETE` | `/api/schedules/{id}` | Change or remove a schedule |

Example request body:

```json
{
  "name": "Get users",
  "method": "GET",
  "url": "https://api.example.com/users",
  "headers": "{\"Accept\":\"application/json\"}",
  "body": "",
  "assertions": [
    {"type":"STATUS_CODE_EQUALS","expectedValue":"200"},
    {"type":"JSON_PATH_EQUALS","path":"$.data[0].id","expectedValue":"42"}
  ]
}
```

Supported methods are `GET`, `POST`, `PUT`, `PATCH`, and `DELETE`. Missing records return `404`; invalid payloads return `400` with field-level details. Successful creation returns `201`, and deletion returns `204`.

Execution results include the upstream status code, response headers, response body, elapsed time, and whether the response body was truncated. The executor has configurable connection/response timeouts and 1 MiB request and response body limits by default. It only allows HTTP/HTTPS, blocks loopback/private/link-local/reserved destinations, pins DNS resolution through the HTTP client's resolver, and does not follow redirects. These controls reduce SSRF exposure; production deployments should also restrict outbound network access at the infrastructure layer.

Saved requests can define assertions in the request payload's `assertions` array. Supported types are `STATUS_CODE_EQUALS`, `RESPONSE_TIME_LESS_THAN_MS`, `BODY_CONTAINS`, and `JSON_PATH_EQUALS`. JSONPath supports root selection, object properties, and array indexes (for example `$.data.items[0].id`). Text JSON values compare as unquoted text; numbers, booleans, and structured values compare as JSON. Execution responses include per-assertion pass/fail details. Collections are private to the authenticated account, run requests sequentially in their saved order, and return each request's execution and assertion results.

Manual, collection, and scheduled runs are stored in PostgreSQL with response status, timing, assertion results, error details, and the bounded response body. History endpoints are owner-scoped; list responses omit response bodies and fetch them only when a detail row is opened. Schedules run at intervals from 5 minutes to 7 days while the backend process is online. The scheduler claims due rows under PostgreSQL row locks, then executes outside the claim transaction. Set `SCHEDULER_POLL_INTERVAL_MS` to change how often the backend checks for due work. This is an in-process scheduler; schedules do not run while the backend is stopped.

The Authorization tab sends credentials only with that execution; it does not add them to saved headers. Header values entered in the Headers tab are saved in PostgreSQL.

Saved request list and detail reads use a five-minute Redis cache keyed by account ID. Create, update, and delete operations evict the affected account's cached list and item after the PostgreSQL transaction commits. If Redis is unavailable or a cache operation fails, the backend logs the cache error and serves the read from PostgreSQL. Set `SAVED_REQUEST_CACHE_TTL_SECONDS` to change the cache lifetime. Redis is a disposable cache; PostgreSQL remains the source of truth.

GitHub Actions runs the backend Maven verification suite, creates a production frontend build, then starts the Docker Compose stack and checks health plus authenticated request creation and reads against PostgreSQL. The Compose smoke job uses temporary CI-only credentials and removes its volumes when finished. Workflow file: `.github/workflows/ci.yml`.

Cloud deployment steps and currently verified free-tier caveats are in [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md). The backend has a production profile with Flyway-managed PostgreSQL schema and Hibernate validation; [docs/INTERVIEW_NOTES.md](docs/INTERVIEW_NOTES.md) summarizes architecture decisions and discussion prompts.

Kafka asynchronous execution is available for saved requests. Set `KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`) to a reachable Kafka broker before submitting jobs. The API writes each job and its status to PostgreSQL, publishes the job ID to `apiforge.execution.jobs`, and workers save execution output to normal history. Jobs are private to their owner and can be polled until `COMPLETED` or `FAILED`. Existing synchronous and scheduled flows remain available. Kafka is not bundled into the application; the broker must be started separately.

All request management and execution endpoints require `Authorization: Bearer <token>`. Saved requests are owned by their creator and other accounts receive `404` when requesting them. Existing rows created before account support remain in PostgreSQL with no owner and are not exposed through the API.

### Build and tests

```sh
cd backend
./mvnw clean verify
```

The unit and MVC tests use mocked services and do not connect to a database. GitHub Actions additionally runs a Docker Compose smoke test against PostgreSQL, Redis, Kafka, and the frontend. PostgreSQL is the only configured application database.

## Planned milestones

1. Backend foundation and API request CRUD (complete)
2. External API execution with SSRF protections (complete)
3. React frontend and backend integration (complete)
4. Authentication and authorization (complete)
5. Assertions and collections (complete)
6. Execution history and scheduling (complete)
7. Kafka asynchronous execution (complete)
8. Redis and Docker (complete)
9. Automated tests and CI/CD (complete)
10. Cloud deployment and interview documentation (current)
