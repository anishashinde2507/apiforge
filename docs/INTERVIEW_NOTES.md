# APIForge interview notes

## 60-second overview

APIForge is a modular-monolith API testing platform. React provides a request builder, collections, assertions, execution history, and schedules. A Java 17 Spring Boot API handles authentication, request execution, and ownership checks. PostgreSQL stores users, saved requests, collections, schedules, async job state, and execution history. Kafka decouples queued request execution, and Redis caches owner-scoped saved-request reads. Docker Compose runs the same stack locally; GitHub Actions verifies the backend, frontend build, and a multi-container smoke flow.

## Architecture choices

- **PostgreSQL as the source of truth:** relational ownership and collection relationships need transactions and constraints. Redis is an expiring, recoverable read cache.
- **Modular monolith before service extraction:** auth, request management, execution, collections, scheduling, and async jobs remain clear Spring modules. This keeps early local development and deployment simpler.
- **Kafka for jobs that should not hold an HTTP request open:** the API writes a private job row, publishes its ID after the PostgreSQL transaction commits, and a consumer updates the job and normal execution history. The client polls an owner-scoped status endpoint.
- **Redis cache isolation:** keys include the account ID. Writes evict affected keys after PostgreSQL commits; cache errors are logged and reads fall back to PostgreSQL.
- **PostgreSQL migrations for production:** Flyway records schema versions and Hibernate runs in `validate` mode in the production profile.
- **SSRF controls around outbound requests:** only HTTP/HTTPS is accepted, private and reserved addresses are blocked, DNS resolution is pinned for execution, and redirects are disabled.
- **Owner-scoped APIs:** user ID comes from the signed JWT; repositories filter by owner to avoid returning another account's resources.

## Tradeoffs and known limits

- Scheduling is an in-process poller. It stops while the backend is down and needs coordination before horizontally scaling backend replicas.
- Redis caching is intentionally limited to saved-request reads. The app remains correct without cache hits.
- Kafka jobs are asynchronous, but the client currently polls. At-least-once delivery means an interrupted worker can require retry; request side effects may occur more than once for non-idempotent upstream endpoints.
- The cloud recipe is suitable for a portfolio demo. Free provider plans sleep, cap usage, expire, or lack backups; it is not a production availability commitment.
- The CI Compose smoke test exercises registration and database-backed request create/list through the frontend proxy. Kafka broker connectivity starts in Compose; the async job-specific behavior also has isolated service tests.

## Questions to practice

1. Why store execution history in PostgreSQL instead of Redis?
2. What does the after-commit Kafka publish solve, and what crash window remains between the database commit and publish?
3. How would you make job submission reliable across that dual-write failure window? Discuss a transactional outbox and idempotent consumers.
4. How would scheduled execution behave with multiple backend replicas? Discuss PostgreSQL claims, leader election, or moving schedules to a durable queue.
5. How do DNS pinning and private-address checks reduce SSRF risk? What network egress policy would you add in production?
6. Which signals would you monitor: queue lag, execution duration/failure, DB pool saturation, cache hit rate, and scheduler lateness?
7. What would need to change before extracting the execution worker into a separate service?

## Useful commands

```sh
cd backend && ./mvnw clean verify
cd .. && docker compose up --build --wait
docker compose logs -f backend
docker compose down
```
