# Student Placement Portal — Authentication

The React/Vite frontend provides role-specific sign-in, registration, session restoration, sign-out, and password change. It uses Axios with a shared authenticated API client and React Router for page routing.

## Run locally

1. Set `VITE_API_PROXY_TARGET` in `.env` to the backend origin (for example, `http://localhost:8080`) and start the Spring Boot API.
2. From this folder, run `npm install` once and then `npm run dev`.
3. Open the Vite URL (normally `http://localhost:5173`). Vite proxies `/api` requests to the configured backend origin.

`VITE_API_BASE_URL` defaults to `/api/v1`. Set it only when calling an API hosted at a different origin; the backend must allow that exact origin through `FRONTEND_ORIGIN`. `VITE_API_PROXY_TARGET` is used by the local Vite development proxy. The checked-in `.env.example` provides local defaults. Frontend variables prefixed with `VITE_` may be exposed to the browser and must never contain secrets.

The access token is kept in memory only. The API refresh cookie is HttpOnly and is sent with credentialed requests. The client restores the session on reload and retries an expired access token once. The public home, login, and registration pages render while session restoration runs so an unavailable backend does not leave the initial screen blank.

The home page links to separate role routes:

- Sign-in: `/auth/login/student`, `/auth/login/college`, `/auth/login/company`, `/auth/login/admin`
- Registration: `/auth/register/student`, `/auth/register/college`, `/auth/register/company`

Student registration requires the college and department IDs already present in the database. New student accounts must be approved by their selected college before they can sign in; colleges review and approve or reject registrations in the Students section of their dashboard. Admin accounts are provisioned by the backend and cannot be registered through the frontend.

UI components are grouped into `src/components/atoms`, `molecules`, and `organisms`; routed views are in `src/pages`.
