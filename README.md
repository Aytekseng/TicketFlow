# TicketFlow

[![CI](https://github.com/Aytekseng/TicketFlow/actions/workflows/ci.yml/badge.svg)](https://github.com/Aytekseng/TicketFlow/actions/workflows/ci.yml)

**TicketFlow** is an IT Service Management (ITSM) platform for creating, tracking and resolving support tickets. It uses role-based access control through Keycloak and assigns SLA targets with a rule engine (Drools).

> ⚠️ **Status: Work in progress.** The core ticketing MVP works. Async integrations (Kafka, OpenSearch, e-mail notifications, WebSocket, OpenTelemetry) are on the roadmap.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 17, Spring Boot 4, Spring Security (OAuth2 Resource Server), Spring Data JPA / Hibernate, MapStruct, Lombok, Drools (rule engine), Bean Validation |
| **Frontend** | React 19, TypeScript, Vite, Tailwind CSS, React Router, Axios, keycloak-js |
| **Identity** | Keycloak (OIDC / JWT, RBAC) |
| **Database** | PostgreSQL 17, Flyway migrations, pgAdmin |
| **Infrastructure** | Docker Compose, Mailpit, Apache Kafka + Zookeeper, OpenSearch + Dashboards, OpenTelemetry Collector |

## Architecture

The backend is a containerized, layered monolith:

```
Controller  →  Service (business rules + Drools)  →  Repository  →  PostgreSQL
     ↑              ↑
    DTOs         Mappers (MapStruct)        + Global exception handling (@ControllerAdvice)
```

- Every request carries a Keycloak-issued **JWT**. Realm roles are mapped to Spring Security authorities.
- Every response is wrapped in a standard `ApiResponse<T>` / `ApiError` envelope.
- On first login, the user's Keycloak profile is synced to a local **shadow user** table.

## Roles

| Role | Capabilities |
|---|---|
| `ITSM_USER` | Create tickets, view/update own tickets, view assigned products |
| `ITSM_AGENT` | View ticket pool, claim tickets, add worklogs and internal comments |
| `ITSM_MANAGER` | Assign tickets to agents, view users/agents |
| `ITSM_ADMIN` | Full access, including product inventory management |

## Features

### ✅ Done (MVP)
- Ticket create / list / detail / update, with ownership checks for standard users
- Ticket pool: agents claim tickets, managers assign them
- Automatic SLA target by priority (HIGH 4h · MEDIUM 24h · LOW 48h) and automatic `NEW → IN_PROGRESS` on assignment (Drools rules)
- Comments (internal / external), worklogs (time tracking), file attachments
- Product / asset inventory with owner assignment
- Keycloak login, role-based menus and route guards in the UI
- Flyway-versioned database schema

### 🛠️ Roadmap
- [ ] Security & business-rule hardening (attachment access control, status transition validation, ticket cancellation / soft delete)
- [ ] Kafka audit events
- [ ] E-mail notifications for SLA breaches and status changes (Mailpit)
- [ ] OpenSearch full-text ticket search
- [ ] WebSocket real-time notifications
- [ ] OpenTelemetry tracing
- [ ] Unit & integration tests (JUnit 5, Mockito, Testcontainers)
- [ ] Reports dashboard
- [ ] Keycloak realm export for one-command setup

## Getting Started

### Prerequisites
- Docker & Docker Compose
- Java 17+ and Maven (or the included `mvnw`)
- Node.js 20+

### 1. Configure the environment
```bash
cp .env.example .env
# then replace every CHANGE_ME value in .env
```

### 2. Start the infrastructure
```bash
docker compose up -d
```
This starts PostgreSQL, pgAdmin, Keycloak, Mailpit, Kafka, OpenSearch and the OpenTelemetry Collector. Flyway applies the database migrations automatically.

### 3. Configure Keycloak
Open Keycloak (default `http://localhost:8081`) and create:
- Realm: `itsm_realm`
- Public client: `itsm_client` (redirect URI `http://localhost:8083/*`)
- Realm roles: `ITSM_USER`, `ITSM_AGENT`, `ITSM_MANAGER`, `ITSM_ADMIN`
- Test users, each assigned one of these roles

### 4. Run the backend
```bash
cd itsm_backend
# set SPRING_DATASOURCE_PASSWORD (and ATTACHMENT_UPLOAD_DIR) in your environment first
./mvnw spring-boot:run
```
The API runs on `http://localhost:8082/api/v1`.

### 5. Run the frontend
```bash
cd itsm_frontend
npm install
npm run dev
```
The app runs on `http://localhost:8083`.

## Project Structure

```
├── itsm_backend/        # Spring Boot application (com.aytekaksu.ticketflow)
│   └── src/main/
│       ├── java/…/      # config, controller, service, repository, entity, dto, mapper, exception
│       └── resources/   # application.yaml, Flyway migrations, Drools rules
├── itsm_frontend/       # React + Vite SPA
├── docker-compose.yml   # Infrastructure services
└── .env.example         # Environment variable template
```

## Author

**Aytek Aksu**
