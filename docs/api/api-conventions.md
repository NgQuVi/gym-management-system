# API Conventions

- Public APIs use `/api/v1/...` and are reached through API Gateway.
- Service-to-service APIs use `/internal/v1/...`.
- Payloads use JSON and timestamps use ISO 8601 UTC.
- Error responses will use one consistent documented envelope once API implementation begins.
- Each business microservice includes springdoc OpenAPI support. Swagger UI is available at `/swagger-ui.html` when the service runs.
- Inter-service communication is REST/JSON with Spring Cloud OpenFeign. There are no internal clients in this skeleton yet.
- API Gateway uses Spring WebFlux because Spring Cloud Gateway is reactive; business services use Spring MVC.