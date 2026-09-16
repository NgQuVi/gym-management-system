# Gym Management System

## Overview

Monorepo skeleton for a gym-management specialization project. It contains eight Spring Boot backend applications, a Spring MVC/Thymeleaf admin application, a Flutter mobile application, local Docker orchestration, CI workflow skeletons, and architecture documentation. No business workflows are implemented yet.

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
| MySQL | 3306 |

## Requirements

- JDK 21 or newer capable of compiling with `--release 21`
- Flutter stable and Dart
- Docker Desktop with Docker Compose
- Git; GitHub CLI is optional for repository creation

Maven does not need to be installed because the repository includes Maven Wrapper.

## Local Development

Copy `.env.example` to `.env`, replace placeholder local passwords, then start required applications. Never commit `.env`.

## Docker

Validate with `docker compose config` and start the skeleton with `docker compose up --build`. Flutter is not containerized. The MySQL bootstrap creates empty database namespaces only.

## Environment Variables

`.env.example` documents MySQL credentials, per-service database names, future JWT settings, internal service URLs, API Gateway URL, and CORS origins. Secrets must be supplied outside source control.

## Flutter Setup

```powershell
cd mobile-app
flutter pub get
flutter analyze
flutter test
flutter run
```

Open `mobile-app/` directly in Android Studio or VS Code.

## Backend Setup

Build all Java projects with `./mvnw.cmd test` on Windows or `./mvnw test` on Unix. Run an individual project with `./mvnw.cmd -f backend/auth-service/pom.xml spring-boot:run` after its database is available.

## Admin Web Setup

Run `./mvnw.cmd -f admin-web/pom.xml spring-boot:run`, then open `http://localhost:8090`. Admin Web calls only API Gateway; it has no database connection.

## Git Workflow

Create `feature/*` branches, open pull requests into `develop`, test/review there, and promote reviewed changes to `main`. Use Conventional Commits such as `feat:`, `fix:`, `docs:`, `test:`, `ci:`, and `chore:`.

## API Documentation

Public routes use `/api/v1/...`; internal routes use `/internal/v1/...`. Each business service includes OpenAPI support at `/swagger-ui.html` when running. See `docs/api/api-conventions.md`.

## CI/CD

GitHub Actions skeletons validate backend, Admin Web, Flutter, and Docker changes. Railway deployment is intentionally manual and guarded until secrets and service IDs are configured.

## Railway Deployment

The intended topology exposes API Gateway and Admin Web publicly while keeping business services and MySQL private. See `docs/deployment/railway.md`.

## Project Status

**Initial Architecture / Project Skeleton**

The repository provides buildable foundations only. Authentication, memberships, bookings, payments, domain entities, migrations, and other business behavior remain future work.