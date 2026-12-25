# Student Placement Portal — Spring Boot API

The API currently implements the authentication module under `/api/v1/auth`: role-specific registration, login, rotating refresh tokens, logout, and password change.

Student registrations remain pending until the associated college approves them. Pending or rejected students cannot log in or refresh a session.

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

## Deploy on Render with Docker

Create a Render Web Service from this repository, select **Docker**, and set the Root Directory to `StudentPlacementPortalBackend`. Render will build this directory's `Dockerfile`; the application listens on Render's `PORT` environment variable.

Add these environment variables in Render (do not upload or commit `.env`):

- `DATABASE_URL`: JDBC PostgreSQL URL, for example `jdbc:postgresql://<host>:5432/postgres?sslmode=require`
- `DATABASE_USERNAME` and `DATABASE_PASSWORD`: database credentials
- `JWT_SECRET`: Base64-encoded random key of at least 32 bytes before encoding
- `FRONTEND_ORIGIN`: exact deployed frontend origin, including `https://`
- `REFRESH_COOKIE_SECURE`: `true`
- `RESUME_STORAGE_PROVIDER`: `supabase`
- `SUPABASE_URL`: project URL, such as `https://<project-ref>.supabase.co`
- `SUPABASE_SECRET_KEY`: server-side Supabase secret API key (`sb_secret_...`)
- `SUPABASE_RESUME_BUCKET`: `Student_Placement_Portal_resume`

For the first deployment only, optionally set `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` (at least 12 characters), and `BOOTSTRAP_ADMIN_NAME`. Remove the bootstrap variables after the admin is created.

Keep the Supabase bucket private. The backend sends its secret API key in the `apikey` header for Storage API requests, while student and company resume downloads continue through the authenticated API. Never put the secret key in the frontend or commit it. Configure the bucket's allowed MIME type as `application/pdf`; uploads are limited to 2 MB by the API.

Local development defaults to filesystem storage. Set `RESUME_STORAGE_PROVIDER=supabase` and the Supabase variables in the backend `.env` to test the bucket locally. Existing resumes in local storage are not migrated automatically; copy any that must be retained into the bucket using their existing UUID filenames.

For development, a local JWT secret and non-secure refresh cookie are configured by default. **Before deployment**, set `JWT_SECRET` to a Base64-encoded random key of at least 32 bytes, `REFRESH_COOKIE_SECURE=true`, and `FRONTEND_ORIGIN` to the exact HTTPS frontend origin. Set the database credentials through environment variables as well.

An administrator is never created through public registration. To create the first admin, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` in the backend environment before startup; the bootstrap runs only when that email does not already exist. Use a unique password of at least 12 characters and remove the bootstrap credentials from the environment after setup.

## Authentication endpoints

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `PUT /api/v1/auth/change-password`

Access tokens are signed HS256 JWTs with a 15-minute lifetime. Refresh tokens are random, stored only as SHA-256 hashes, rotated on refresh, and delivered in an HttpOnly, SameSite=Strict cookie. Login and registration have an in-memory per-IP rate limit suitable for a single local instance; use a shared rate-limit store for multi-instance deployment.

## Password reset by email

Students, colleges and companies can reset a password with a 6-digit code. Admins cannot.

Set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` and `MAIL_FROM` in `.env`.
For Gmail, use `smtp.gmail.com`, port `587` and an app password. Hibernate creates the
`password_reset_challenges` table on startup.

Endpoints (all `POST`, under `/api/v1/auth/password-reset`): `/request`, `/verify`, `/complete`.
Codes last 5 minutes, allow 5 attempts, and can be requested once a minute, 5 times an hour per email.
