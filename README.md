# Gym Management System

## Overview

Monorepo skeleton for a gym-management specialization project. It contains eight Spring Boot backend applications, a Spring MVC/Thymeleaf admin application, a Flutter mobile application, local Docker orchestration, CI workflow skeletons, and architecture documentation.

The Admin Web includes a local demo login so the web console can be opened immediately after starting Docker:

```text
Username: admin
Password: admin123
```

Business workflows such as member management, bookings, memberships, payments, reports, and production authentication are not implemented yet.

## Architecture

Flutter and Admin Web communicate only through API Gateway. The gateway routes REST/JSON requests to independently deployable services. Each business service owns a separate MySQL database. See `docs/architecture/` for decisions and boundaries.

## Technology Stack

- Java 21, Spring Boot 3.5.15, Spring Cloud 2025.0.3, Maven
- Spring Cloud Gateway, Spring MVC, Spring Data JPA, Validation, OpenFeign, springdoc OpenAPI
- Thymeleaf, HTML, CSS and JavaScript
- Flutter stable and Dart with Riverpod, Dio, GoRouter and secure storage
- MySQL 8.4, Docker Compose, GitHub Actions and planned Railway deployment

## Repository Structure

```text
backend/        Eight Spring Boot backend applications
admin-web/      Spring MVC + Thymeleaf administration shell
mobile-app/     Flutter mobile application
infrastructure/ Docker, Railway and scripts
docs/           Architecture, API, database and deployment documentation
.github/        CI workflows and collaboration templates
```

## Services

`api-gateway`, `auth-service`, `member-service`, `membership-service`, `trainer-service`, `booking-service`, `notification-service`, and `reporting-service` are independent Maven projects. Responsibility details are in `docs/architecture/service-boundaries.md`.

## Local Ports

| Application | Port |
|---|---:|
| API Gateway | 8080 |
| Auth Service | 8081 |
| Member Service | 8082 |
| Membership Service | 8083 |
| Trainer Service | 8084 |
| Booking Service | 8085 |
| Notification Service | 8086 |
| Reporting Service | 8087 |
| Admin Web | 8090 |
| MySQL Docker | 3307 |

MySQL uses port `3307` on the host machine to avoid conflicts with a local Windows/MySQL installation that may already use `3306`. Inside Docker, backend services still connect to MySQL through `mysql:3306`.

## Requirements

- JDK 21 or newer capable of compiling with `--release 21`
- Flutter stable and Dart
- Docker Desktop with Docker Compose
- Git; GitHub CLI is optional for repository creation

Maven does not need to be installed because the repository includes Maven Wrapper.

## Quick Start With Docker

Use Docker Compose when you want to run the whole local system without opening IntelliJ.

1. Open Docker Desktop and wait until Docker is running.

2. Open PowerShell and go to the project folder:

   ```powershell
   cd E:\gym-management-system
   ```

   If you cloned the repository into another folder, use that folder instead.

3. Create a local environment file:

   ```powershell
   Copy-Item .env.example .env
   ```

   Keep `.env` local. Do not commit it.

4. Validate the Docker Compose file:

   ```powershell
   docker compose config --quiet
   ```

   No output means the compose file is valid.

5. Build and start all services:

   ```powershell
   docker compose up -d --build
   ```

   The first run can take several minutes because Docker has to build Java images and download Maven dependencies.

6. Check that containers are running:

   ```powershell
   docker compose ps
   ```

   You should see `Up` for these services:

   ```text
   mysql
   api-gateway
   auth-service
   member-service
   membership-service
   trainer-service
   booking-service
   notification-service
   reporting-service
   admin-web
   ```

7. Open the Admin Web:

   ```text
   http://localhost:8090/login
   ```

8. Sign in with the demo account:

   ```text
   Username: admin
   Password: admin123
   ```

9. Optional health checks:

   ```text
   http://localhost:8090/actuator/health
   http://localhost:8080/actuator/health
   ```

## Docker Operations

View live logs for all services:

```powershell
docker compose logs -f
```

View logs for only Admin Web:

```powershell
docker compose logs -f admin-web
```

Restart only Admin Web after changing admin code:

```powershell
docker compose up -d --build admin-web
```

Stop all containers:

```powershell
docker compose down
```

Stop containers and remove the MySQL data volume:

```powershell
docker compose down -v
```

Use `docker compose down -v` only when you intentionally want to reset local database data.

## Do You Need Local MySQL?

No. For local demo and normal Docker-based development, do not create MySQL databases manually on Windows. Docker Compose starts a dedicated MySQL container and maps it to:

```text
localhost:3307
```

The backend services run inside Docker and connect to MySQL through:

```text
mysql:3306
```

Use a manually installed MySQL only if you deliberately run backend services outside Docker and want to point them to your own database.

## Environment Variables

`.env.example` documents MySQL credentials, per-service database names, future JWT settings, internal service URLs, API Gateway URL, CORS origins, and the demo Admin Web credentials. Secrets must be supplied outside source control.

## Flutter Setup

```powershell
cd mobile-app
flutter pub get
flutter analyze
flutter test
flutter run
```

Open `mobile-app/` directly in Android Studio or VS Code.

## Backend Setup Without Docker Apps

Docker Compose is the recommended way to run the full system. If you want to code and debug with IntelliJ, keep MySQL running in Docker:

```powershell
docker compose up -d mysql
```

Then run a service from IntelliJ, or use Maven Wrapper:

```powershell
.\mvnw.cmd -pl backend/auth-service spring-boot:run
```

Build and test all Java projects:

```powershell
.\mvnw.cmd test
```

## Admin Web Setup Without Docker

Run Admin Web with Maven:

```powershell
.\mvnw.cmd -pl admin-web spring-boot:run
```

Then open:

```text
http://localhost:8090/login
```

Use:

```text
admin / admin123
```

Admin Web calls API Gateway for backend data. The current demo login is in-memory and does not read users from MySQL.

## Git Workflow

Create `feature/*` branches, open pull requests into `develop`, test/review there, and promote reviewed changes to `main`. Use Conventional Commits such as `feat:`, `fix:`, `docs:`, `test:`, `ci:`, and `chore:`.

## API Documentation

Public routes use `/api/v1/...`; internal routes use `/internal/v1/...`. Each business service includes OpenAPI support at `/swagger-ui.html` when running. See `docs/api/api-conventions.md`.

## CI/CD

GitHub Actions skeletons validate backend, Admin Web, Flutter, and Docker changes. Railway deployment is intentionally manual and guarded until secrets and service IDs are configured.

## Railway Deployment

The intended topology exposes API Gateway and Admin Web publicly while keeping business services and MySQL private. See `docs/deployment/railway.md`.

## Project Status

**Initial Architecture / Project Skeleton With Admin Demo Login**

The repository provides buildable foundations and a local Admin Web demo login. Full authentication, memberships, bookings, payments, domain entities, database migrations, and other business behavior remain future work.
