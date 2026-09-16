# System Architecture

The system is a monorepo with two clients and eight Spring Boot backend applications.

```text
Flutter mobile app ----\
                        >---- API Gateway ---- REST/JSON ---- Microservices ---- MySQL schemas
Browser ---- Admin Web-/
```

- The Flutter app is a shared client for guests, members, and trainers.
- Admin Web is a server-rendered Spring MVC/Thymeleaf application and never connects to service databases.
- API Gateway is the only backend entry point for clients. It owns routing and CORS; JWT enforcement is future work.
- Each microservice owns exactly one MySQL database and communicates with other services over REST/JSON.
- Docker Compose provides local orchestration and the `gym-network` network.
- Railway is the intended hosted environment. API Gateway and Admin Web are public; services and MySQL remain private.

This repository is an initial skeleton, not a completed product.