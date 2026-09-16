# Service Boundaries

| Service | Responsibility |
|---|---|
| API Gateway | Public entry point, routing, CORS, future JWT handling |
| Auth Service | Accounts, authentication, authorization, JWT and refresh tokens |
| Member Service | Member information, profiles and management |
| Membership Service | Packages, memberships, registration history, renewal, status and related payment records |
| Trainer Service | Trainer profiles, availability and reviews |
| Booking Service | Requests, accept/reject/cancel, appointments and training-session completion |
| Notification Service | System, booking and membership notifications; future push integration |
| Reporting Service | Administrative dashboards, reports, statistics and aggregated data |

Boundaries are enforced by database ownership. A service must not query another service's schema; it calls the owning service's internal REST API instead.