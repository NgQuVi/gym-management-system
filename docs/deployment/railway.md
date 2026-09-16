# Railway Deployment

## Intended topology

Public services:

- API Gateway
- Admin Web

Private services:

- Auth, Member, Membership, Trainer, Booking, Notification and Reporting services
- MySQL

The mobile app consumes only the public API Gateway domain. Internal service URLs should use Railway private networking. Secrets belong in Railway variables and GitHub Secrets, never in source control.

The workflow in `.github/workflows/deploy-railway.yml` is a guarded manual placeholder. No production deployment is claimed until `RAILWAY_TOKEN`, project/service configuration, domains and health checks are supplied and verified.