# Database Architecture

One MySQL server hosts separate databases: `auth_db`, `member_db`, `membership_db`, `trainer_db`, `booking_db`, `notification_db`, and `reporting_db`.

Each microservice has credentials/configuration only for its own database. Cross-database queries and shared business tables are forbidden. Docker's initialization script creates only the empty database namespaces; it creates no business tables.

Future primary business entities use `java.util.UUID`, with a documented MySQL representation selected during data modeling. Auto-increment `Long` is not the default for primary business identifiers.

Hibernate is configured with `ddl-auto: validate`; migrations and business schemas will be introduced explicitly in a later phase.