# Student Placement Portal — Authentication

The React/Vite frontend provides role-specific sign-in, registration, session restoration, sign-out, and password change. It uses Axios with a shared authenticated API client and React Router for page routing.

## Run locally

1. Start the Spring Boot API on `http://localhost:8080`.
2. From this folder, run `npm install` once and then `npm run dev`.
3. Open the Vite URL (normally `http://localhost:5173`). Vite proxies `/api` requests to the backend.

Set `VITE_API_BASE_URL` only when the API is hosted at a different origin; the backend must allow that exact origin through `FRONTEND_ORIGIN`.
The checked-in `.env.example` contains only the local API base URL. Frontend variables prefixed with `VITE_` are bundled for the browser and must never contain secrets.

The access token is kept in memory only. The API refresh cookie is HttpOnly and is sent with credentialed requests. The client restores the session on reload and retries an expired access token once.

The home page links to separate role routes:

- Sign-in: `/auth/login/student`, `/auth/login/college`, `/auth/login/company`, `/auth/login/admin`
- Registration: `/auth/register/student`, `/auth/register/college`, `/auth/register/company`

Student registration requires the college and department IDs already present in the database. Admin accounts are provisioned by the backend and cannot be registered through the frontend.

UI components are grouped into `src/components/atoms`, `molecules`, and `organisms`; routed views are in `src/pages`.
