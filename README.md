# Gym Management System

Gym Management System is a monorepo built around a modular-monolith backend. The runtime uses one Spring Boot application (`backend/gym-api`) and one MySQL database (`gym_db`), while keeping business domains separated into modules so they can be extracted into services later if needed.

The Admin Web authenticates Admin and Receptionist accounts through `gym-api`; it does not keep a separate local user store.

## Architecture

Flutter and Admin Web call `gym-api` directly. The backend contains the following domain modules in one deployable application:

- `auth`
- `member`
- `membership`
- `trainer`
- `booking`
- `notification`
- `reporting`
- `shared` for cross-cutting configuration, security, errors, web, audit, and pagination

All modules use the same `gym_db` database and are built, deployed, and operated as one backend application.

## Repository Structure

```text
backend/gym-api/   Main modular-monolith Spring Boot API
admin-web/        Spring MVC + Thymeleaf administration shell
mobile-app/       Flutter application
infrastructure/   Docker and deployment support files
docs/             Architecture, API, database, and deployment documentation
```

## Technology Stack

- Java 21, Spring Boot 3.5, Maven
- Spring MVC, Spring Security, Spring Data JPA, Validation, Actuator, springdoc OpenAPI
- Thymeleaf for Admin Web
- Flutter/Dart with Riverpod, Dio, GoRouter, and secure storage
- MySQL 8.4, Docker Compose, and GitHub Actions

## Local Ports

| Application | Port |
|---|---:|
| Gym API | 8080 |
| Admin Web | 8090 |
| MySQL Docker (host) | 3307 |

MySQL listens on `3307` on the host to avoid conflicts with a local MySQL installation. Containers connect internally through `mysql:3306`.

## Quick Start With Docker

Docker Desktop is the only database prerequisite; a local MySQL installation is not required.

```powershell
cd E:\gym-management-system
Copy-Item .env.example .env
docker compose up -d --build
docker compose ps
```

Open:

- Admin login: http://localhost:8090/login
- Backend health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html
- Module inventory: http://localhost:8080/api/v1/system/modules

The default Compose runtime contains only `mysql`, `gym-api`, and `admin-web`.

To inspect or stop the stack:

```powershell
docker compose logs -f
docker compose down
```

Use `docker compose down -v` only when you intentionally want to delete the Docker MySQL data volume.

## Running Gym API Locally

With MySQL available at the configured host and port:

```powershell
.\mvnw.cmd -pl backend/gym-api spring-boot:run
```

The datasource can be configured through:

```text
MYSQL_HOST=localhost
MYSQL_PORT=3306
GYM_DB_NAME=gym_db
MYSQL_USER=gym_user
MYSQL_PASSWORD=your_password
```

Do not commit `.env` or real credentials.

## Authentication

The existing phone/password and JWT implementation now lives inside the `auth` module of `gym-api`:

```text
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/change-password
GET  /api/v1/auth/me
```

For a new local database, an initial Admin account can be created from the optional
`AUTH_BOOTSTRAP_ADMIN_ENABLED`, `BOOTSTRAP_ADMIN_PHONE`, `BOOTSTRAP_ADMIN_EMAIL`, and
`BOOTSTRAP_ADMIN_PASSWORD` environment settings. The bootstrap password is hashed before storage
and is never written to application logs.

## Flutter API URL

The base URL is centralized in `mobile-app/lib/core/config/app_config.dart`:

- Android emulator: `http://10.0.2.2:8080`
- Windows, web, and other local targets: `http://localhost:8080`

The mobile app talks directly to `gym-api`.

## Admin Web

Admin Web runs on port `8090` and reads the backend address from `API_BASE_URL`. Docker Compose sets it to `http://gym-api:8080`. The legacy `API_GATEWAY_URL` setting remains accepted as a temporary local compatibility fallback.

## Build and CI

The backend workflow builds and tests `backend/gym-api`. The Docker workflow validates Compose and builds `gym-api` plus `admin-web`.

## Deployment Direction

Deploy one `gym-api`, one `admin-web`, and a managed MySQL database. Domain modules remain internal to `gym-api` until measured scale or team boundaries justify a different deployment model.
