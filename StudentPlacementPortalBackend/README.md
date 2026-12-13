# Student Placement Portal — Spring Boot API

The API currently implements the authentication module under `/api/v1/auth`: role-specific registration, login, rotating refresh tokens, logout, and password change.

The backend is organized by feature under `auth/`, with `controller`, `service`, `dao`, `dto`, and `config` subpackages. Shared API response types and security configuration live outside the feature package.

## Run locally

Requirements: Java 21, Maven (or the included wrapper), and PostgreSQL.

Create a PostgreSQL database named `student_placement_portal` and apply the portal schema from `student_placement_portal_api_security_specification.md`. The default local connection is `localhost:5432` with username `postgres`; set `DATABASE_PASSWORD` in `.env` or the process environment.

Copy `.env.example` to `.env` and fill in the local database password, a Base64-encoded random `JWT_SECRET` (at least 32 bytes before encoding), and bootstrap admin credentials if creating the first admin. Spring Boot loads this file when started from this backend directory. Do not commit `.env`; it is ignored by Git.

To generate a JWT key in PowerShell without printing it to the console, run this in the same terminal before starting the API:

```powershell
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$keyBytes = New-Object byte[] 32
$random.GetBytes($keyBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
$random.Dispose()
```

From this directory:

```powershell
.\mvnw.cmd spring-boot:run
```

For development, a local JWT secret and non-secure refresh cookie are configured by default. **Before deployment**, set `JWT_SECRET` to a Base64-encoded random key of at least 32 bytes, `REFRESH_COOKIE_SECURE=true`, and `FRONTEND_ORIGIN` to the exact HTTPS frontend origin. Set the database credentials through environment variables as well.

An administrator is never created through public registration. To create the first admin, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` in the backend environment before startup; the bootstrap runs only when that email does not already exist. Use a unique password of at least 12 characters and remove the bootstrap credentials from the environment after setup.

## Authentication endpoints

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `PUT /api/v1/auth/change-password`

Access tokens are signed HS256 JWTs with a 15-minute lifetime. Refresh tokens are random, stored only as SHA-256 hashes, rotated on refresh, and delivered in an HttpOnly, SameSite=Strict cookie. Login and registration have an in-memory per-IP rate limit suitable for a single local instance; use a shared rate-limit store for multi-instance deployment.
