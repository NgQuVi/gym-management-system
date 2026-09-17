# Auth Service

Authentication service for Gym Management. It owns `user_accounts`, hashes passwords with BCrypt, and issues signed JWT access and refresh tokens.

## Local demo

Run with the `local` or `dev` profile to enable schema update and seed the four demo roles. All demo accounts initially use `Temp@12345` and must change their password on first login.

| Role | Phone |
|---|---|
| MEMBER | `0900000001` |
| TRAINER | `0900000002` |
| RECEPTIONIST | `0900000003` |
| ADMIN | `0900000004` |

Endpoints are exposed under `/api/v1/auth`: `login`, `refresh`, `change-password`, and `me`. Login and refresh are public; change-password and me require a Bearer access token.

The local/dev `ConsoleEmailService` logs temporary passwords as a mock email delivery. Non-local profiles never log the password.

## Run

```powershell
..\..\mvnw.cmd -f pom.xml spring-boot:run
```
