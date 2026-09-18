# Railway Deployment

## Intended topology

Public services:

- Gym API
- Admin Web

Private services:

- MySQL

The mobile app consumes the public Gym API domain directly. Admin Web uses the internal Gym API address when private networking is available. `gym-api` connects to the managed MySQL instance and uses the single `gym_db` database. Secrets belong in Railway variables and GitHub Secrets, never in source control.

The workflow in `.github/workflows/deploy-railway.yml` is a guarded manual placeholder. No production deployment is claimed until `RAILWAY_TOKEN`, Gym API/Admin Web service configuration, domains, database credentials, and health checks are supplied and verified.
