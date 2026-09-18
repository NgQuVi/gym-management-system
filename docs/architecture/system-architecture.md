# System Architecture

The system is a monorepo with two clients and one modular-monolith Spring Boot backend.

```text
Flutter mobile app ----\
                        >---- gym-api ---- gym_db
Browser ---- Admin Web-/
```

- `gym-api` is the only backend entry point and deployable backend unit.
- The Flutter app calls `gym-api` directly for guest, member, and trainer workflows.
- Admin Web is a server-rendered Spring MVC/Thymeleaf application and calls `gym-api`; it never connects to the database.
- Business code is separated into `auth`, `member`, `membership`, `trainer`, `booking`, `notification`, and `reporting` modules.
- Cross-cutting code lives in `shared`; modules communicate in-process rather than through HTTP clients.
- All modules persist to the single `gym_db` database while retaining explicit package boundaries.
- Docker Compose runs MySQL, `gym-api`, and Admin Web on the `gym-network` network.

Module boundaries should remain clear enough to support a future extraction only when operational needs justify it.
