# URL Shortener (Spring Boot)

A URL shortening service built with Spring Boot, MongoDB and Redis. It creates short links with optional custom aliases and expiry, redirects with low latency using a Redis cache, and tracks click counts using a buffered write strategy.

> Status: work in progress. Items marked TODO are planned and not done yet.

## Tech Stack

- Java 17+, Spring Boot 3
- MongoDB (storage, TTL index for expired links)
- Redis (redirect cache, click counter buffer)
- Bean Validation, Lombok, SLF4J logging
- JMeter (load testing)
- Docker (Redis for now; full compose setup is TODO)

## Features

- Create a short URL from a long URL
- Custom alias (optional) with reserved-word protection
- Link expiry (configurable, MongoDB TTL index cleans up expired documents)
- Redirect using HTTP 302 so every click reaches the server
- Click count per link
- Input validation and consistent JSON error responses (400, 404, 409, 410, 500)
- Unique code generation: 7-character Base62 using `SecureRandom`, with collision retry
- Atomic duplicate protection: the database enforces unique codes, no check-then-insert race
- URL safety checks (SSRF protection class, being hardened)

## Architecture

```
Client
  |
  v
Controller  -->  Service  -->  Redis (cache + click buffer)
                    |
                    v
                MongoDB (source of truth)

Background job (every 60s): Redis click counters  -->  MongoDB
```

### Redirect flow

1. Look up `url:<code>` in Redis.
2. Cache hit: increment `clicks:<code>` in Redis and redirect. MongoDB is not touched.
3. Cache miss: read from MongoDB, check expiry, increment the count, store the URL in Redis with a TTL (the smaller of the link's remaining life and 12 hours), then redirect.
4. If Redis is down, the app falls back to MongoDB and keeps working.

### Click counting

Writing to MongoDB on every redirect was the main bottleneck. Clicks are now counted in Redis with `INCR`. A scheduled job runs every 60 seconds, reads and deletes each counter atomically (`GETDEL`), and adds the value to MongoDB with a single `$inc`. If the MongoDB write fails, the count is put back into Redis.

Trade-offs:
- Much faster redirects, far fewer database writes.
- Clicks not yet flushed can be lost if Redis crashes, and the stats API is eventually consistent. The stats API adds the pending Redis count to the MongoDB count so the number stays fresh.

## API

TODO: verify these paths against the current controller.

| Method | Path | Description |
|---|---|---|
| POST | `/url` | Create a short URL |
| GET | `/url/{code}` | Redirect to the original URL (302) |
| GET | `/url/count/{code}` | Click count, created time, expiry |

Create request:

```json
{
  "url": "https://example.com/some/long/page",
  "cusAlias": "my-link",
  "expiryMinutes": 1440
}
```

`cusAlias` and `expiryMinutes` are optional.

Create response (201):

```json
{
  "shortUrl": "http://localhost:8080/my-link",
  "count": 0,
  "createdAt": "2026-12-11T10:00:00Z",
  "expiresAt": "2026-12-12T10:00:00Z"
}
```

Error response:

```json
{
  "timestamp": "2026-12-11T10:00:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "my-link is already taken"
}
```

## Running locally

Prerequisites: JDK 17+, MongoDB, Docker (for Redis).

1. Start Redis:
   ```
   docker run -d --name redis -p 6379:6379 redis
   ```
2. Make sure MongoDB is running locally.
3. Optional environment variables (defaults are in `application.yaml`):

   | Variable | Meaning | Default |
   |---|---|---|
   | `MONGO_DB` | MongoDB connection URI | `mongodb://localhost:27017/url_shorter_db` |
   | `BASE_URL` | Base used to build short URLs | `http://localhost:8080/` |

4. Run the app:
   ```
   ./mvnw spring-boot:run
   ```

## Load testing

Tool: Apache JMeter. Setup: 50 threads, 10 s ramp-up, 60 s duration, GET on a short link with "Follow Redirects" off, 302 expected, 0% errors in all runs. Everything (app, MongoDB, Redis, JMeter) ran on one laptop, so absolute numbers are only useful for comparing versions.

| Version | Throughput (req/s) | Avg (ms) | p95 (ms) | p99 (ms) |
|---|---|---|---|---|
| MongoDB only | 1,473 | 31 | 102 | 191 |
| Redis cache, count in MongoDB | 1,706 | 26 | 74 | 142 |
| Redis cache + buffered click count | 3,578 to 3,921 (two runs) | 11 to 12 | 22 to 27 | 46 to 53 |

Result: about 2.5x throughput and about 4x lower p95 latency compared with the MongoDB-only version.

Notes:
- The first two rows are single runs. TODO: repeat and average.
- Caching alone gave a modest gain because every redirect still wrote to MongoDB. Removing that write gave the big improvement.

## Roadmap

- [x] Create, redirect and stats APIs
- [x] Custom alias, expiry, validation, error handling
- [x] Redis cache-aside with TTL and fallback
- [x] Buffered click counting (Redis to MongoDB)
- [x] Load test comparison
- [ ] SSRF protection hardening (private IPs, DNS resolution, own domain)
- [ ] Rate limiting per IP (Redis `INCR` + `EXPIRE`, HTTP 429)
- [ ] Dockerfile and docker-compose (app + MongoDB + Redis)
- [ ] Swagger / OpenAPI docs
- [ ] Unit and integration tests
- [ ] CI with GitHub Actions
- [ ] Deployment with a live link

## Design decisions

- **302 instead of 301:** browsers cache 301 redirects, which would hide clicks from the server.
- **MongoDB TTL index:** expired links are removed automatically, but the TTL monitor runs about once a minute, so the service also checks expiry itself and returns 410.
- **Base62 random codes:** 62^7 is about 3.5 trillion combinations; collisions are handled by the unique `_id` plus retry.
- **Redis is optional at runtime:** every Redis call is wrapped so a Redis outage degrades performance instead of causing errors.