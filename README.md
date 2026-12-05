# TicketFlow

[![CI](https://github.com/Aytekseng/TicketFlow/actions/workflows/ci.yml/badge.svg)](https://github.com/Aytekseng/TicketFlow/actions/workflows/ci.yml)

**TicketFlow** is an IT Service Management (ITSM) platform for creating, tracking and resolving support tickets. Customers open tickets, support agents pick them up from a shared pool, and managers follow SLA compliance and team workload on a reports page.

It uses Keycloak for login and role-based access, a Drools rule engine for SLA targets, Kafka for audit events, OpenSearch for Turkish full-text search and OpenTelemetry for request tracing. The whole stack starts with one `docker compose up`.

![Ticket list](docs/screenshots/dashboard.png)

---

## Highlights

- **Role-based access**: four Keycloak realm roles (customer, agent, manager, admin), enforced on every endpoint and reflected in the UI menus and route guards
- **SLA engine**: a Drools rule sets the SLA target from the ticket priority (HIGH 4h · MEDIUM 24h · LOW 48h). A scheduled job finds open tickets past their target and e-mails the agent and the managers, once per ticket
- **Ticket lifecycle**: a shared pool that agents claim tickets from, assignment by managers, validated status transitions, cancellation, internal and customer-visible comments, worklogs and file attachments
- **Asset inventory**: each product has a warranty date and a status. A ticket on an out-of-warranty product shows a "billable" warning
- **E-mail notifications** for status changes, assignments, cancellations and SLA breaches (caught by Mailpit locally)
- **Kafka audit trail**: every ticket change is published as an event to the `ticket-events` topic
- **Full-text search** with OpenSearch: Turkish analyzer with stemming, prefix matching while typing, typo tolerance, and a database fallback when OpenSearch is down
- **Reports**: SLA compliance, average resolution time, tickets by status and priority, and per-agent workload
- **Observability**: OpenTelemetry traces and metrics exported to an OTel Collector, with the trace id in the log lines of each request
- **One-command setup**: Docker Compose runs everything, Keycloak imports a ready-made realm, and a `demo` profile fills an empty database with sample data

## Screenshots

| Ticket detail (SLA breached, out-of-warranty product, internal note) | Reports (manager) |
|---|---|
| ![Ticket detail](docs/screenshots/ticket-detail.png) | ![Reports](docs/screenshots/reports.png) |

| Search | Ticket pool (agent) | Products |
|---|---|---|
| ![Search](docs/screenshots/search.png) | ![Ticket pool](docs/screenshots/pool.png) | ![Products](docs/screenshots/products.png) |

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 17, Spring Boot 4, Spring Security (OAuth2 Resource Server), Spring Data JPA / Hibernate, Flyway, MapStruct, Lombok, Drools, Spring Kafka, Spring Mail |
| **Frontend** | React 19, TypeScript, Vite, Tailwind CSS, React Router, Axios, keycloak-js |
| **Identity** | Keycloak 26 (OIDC / JWT, realm roles) |
| **Data** | PostgreSQL 17, OpenSearch 3 |
| **Messaging** | Apache Kafka 4 (KRaft mode) |
| **Observability** | OpenTelemetry (Spring Boot starter), OpenTelemetry Collector |
| **Testing** | JUnit 5, Mockito, AssertJ, Spring Boot test slices, Testcontainers, JaCoCo |
| **Delivery** | Docker (multi-stage builds), Docker Compose, Nginx, GitHub Actions |

## Architecture

```mermaid
flowchart LR
    Browser["React SPA<br/>(Nginx)"] -- "login (OIDC)" --> KC["Keycloak"]
    Browser -- "REST + JWT" --> API["Spring Boot API"]
    API -- "validates JWT (JWKS)" --> KC
    API --> PG[("PostgreSQL")]
    API -. "after commit" .-> Kafka[["Kafka<br/>ticket-events"]]
    API -. "after commit" .-> OS[("OpenSearch")]
    API -. "after commit / scheduled" .-> Mail["SMTP<br/>(Mailpit)"]
    API -. "traces + metrics" .-> OTel["OTel Collector"]
```

The backend is a layered monolith: controllers, then services that hold the business rules and call Drools, then repositories and PostgreSQL. DTOs are mapped with MapStruct, and every response is wrapped in an `ApiResponse<T>` / `ApiError` envelope by a global exception handler.

When a ticket changes, the service publishes a domain event. Listeners run **after the transaction commits**: they send the Kafka audit event, update the search index and send e-mails. A failure in any of these (for example Kafka being down) never rolls back or slows down the user's request.

### Design decisions

- **The search index repairs itself.** If OpenSearch is down or starts after the backend, the index is marked stale and a scheduled job rebuilds it from PostgreSQL once OpenSearch is reachable. While the index is stale, search falls back to a database query.
- **Public UUIDs.** Tickets are addressed by a UUID in URLs and the API, so internal sequence ids are not exposed or guessable.
- **Shadow users.** On first login, the Keycloak profile (id, name, e-mail, role) is synced to a local `users` table, so tickets can reference users with foreign keys.
- **Each SLA breach is notified only once.** A `sla_breach_notified_at` column guarantees this even though the check runs every few minutes.
- **The JWT issuer and the JWKS address are configured separately.** Tokens carry the browser-facing issuer (`localhost:8081`), while the backend container fetches the signing keys over the Docker network.

## Roles

| Role | Capabilities |
|---|---|
| `ITSM_USER` (customer) | Create tickets, see and update own tickets, comment, see own products |
| `ITSM_AGENT` | Everything above, plus the ticket pool, claiming tickets, internal notes, worklogs and status changes |
| `ITSM_MANAGER` | Assign tickets to agents, see agents, users and reports |
| `ITSM_ADMIN` | Full access, including the product inventory |

## Getting Started

### Prerequisites
- Docker with Docker Compose (about 4 GB of free memory for the whole stack)

### 1. Configure the environment
```bash
cp .env.example .env
# replace every CHANGE_ME value in .env
```

### 2. Start everything
```bash
docker compose up -d --build
```
This builds and starts the backend and frontend together with PostgreSQL, pgAdmin, Keycloak, Kafka, OpenSearch (+ Dashboards), Mailpit and the OpenTelemetry Collector.

- On its first start, Keycloak imports [`keycloak/itsm_realm.json`](keycloak/itsm_realm.json). The file contains the roles, the `itsm_client` client and four demo accounts.
- Flyway creates the database schema.
- With the default `SPRING_PROFILES_ACTIVE=dev,demo`, an empty database is filled with sample products and tickets. When the database already has data, nothing is added.

### 3. Log in

Open **http://localhost:8083** and sign in with one of the demo accounts (password `demo123`):

| Username | Name | Role |
|---|---|---|
| `demo.customer` | Deniz Yılmaz | Customer |
| `demo.agent` | Ece Kaya | Agent |
| `demo.manager` | Murat Demir | Manager |
| `demo.admin` | Selin Aydın | Admin |

### Services

| Service | URL |
|---|---|
| Frontend | http://localhost:8083 |
| Backend API | http://localhost:8082/api/v1 |
| Keycloak | http://localhost:8081 |
| Mailpit (sent e-mails) | http://localhost:8025 |
| OpenSearch Dashboards | http://localhost:5602 |
| pgAdmin | http://localhost:9090 |

All ports can be changed in `.env`.

### Running the backend or the frontend outside Docker

When you work on one side, stop its container and run it from source against the rest of the stack:

```bash
cd itsm_backend
export SPRING_DATASOURCE_USERNAME=<DATABASE_USER from .env>
export SPRING_DATASOURCE_PASSWORD=<DATABASE_PASSWORD from .env>
./mvnw spring-boot:run          # http://localhost:8082
```

```bash
cd itsm_frontend
npm install
npm run dev                     # http://localhost:8083
```

## Tests

```bash
cd itsm_backend
./mvnw verify
```

- **156 tests** cover several layers:
  - unit tests for services, rules and notifiers
  - `@WebMvcTest` security tests for every role
  - `@DataJpaTest` repository tests
  - integration tests against a real PostgreSQL started by Testcontainers
- Docker must be running for the integration tests.
- The coverage report is written to `itsm_backend/target/site/jacoco/index.html`. It currently shows about **79% line** and **64% branch** coverage.

GitHub Actions runs the backend build with all tests and the frontend type check, lint and build on every push and pull request. The coverage report is attached to each run.

## Project Structure

```
├── itsm_backend/            # Spring Boot application (com.aytekaksu.ticketflow)
│   └── src/main/
│       ├── java/…/          # config, controller, service, repository, entity, dto, mapper,
│       │                    # event, messaging (Kafka), notification (e-mail), search (OpenSearch), demo
│       └── resources/       # application.yaml, Flyway migrations, Drools rules
├── itsm_frontend/           # React + Vite SPA, served by Nginx in Docker
├── keycloak/                # Realm imported by Keycloak on first start
├── docs/screenshots/        # Images used in this README
├── docker-compose.yml       # The whole stack
├── otel-collector-config.yaml
└── .env.example             # Environment variable template
```

## Possible Improvements

- **Transactional outbox for Kafka**: audit events are sent after the database commit. If the broker stays down longer than the producer's retry window, or the application stops right after the commit, an event can be lost. Writing events to an outbox table in the same transaction would guarantee delivery.
- **Real-time updates with WebSocket**: the UI currently loads fresh data when a page is opened. Pushing ticket changes over WebSocket would update the pool and ticket pages for agents immediately.
- **Retirement rule for failing products**: product status is changed by hand. A Drools rule could flag a product for retirement when it keeps producing tickets within a short period.

## Author

**Aytek Aksu**
