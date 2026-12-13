# Student Placement Portal

A role-based placement system with a React/Vite frontend and a Spring Boot REST API. It supports administrator, college, company/recruiter, and student workflows. The API uses PostgreSQL, JWT access tokens, and an HttpOnly refresh-token cookie.

## What the project does

- **Admin:** reviews colleges, creates college accounts, and views portal-wide placement metrics.
- **College:** manages departments, approves companies, reviews students, and views college placement analytics.
- **Company/recruiter:** maintains its profile, requests college access, publishes jobs, reviews applicants, updates application status, and schedules interviews.
- **Student:** maintains a profile and skills, uploads a PDF resume, browses eligible jobs, checks skill gaps, applies, and follows applications/interviews.
- **Authentication:** role-specific registration/login, password changes, JWT sessions, refresh-token rotation, and logout.

The public home page does not display an Admin link. The administrator sign-in page remains available directly at `/auth/login/admin`.

## Project layout

```text
StudentPlacementPortal/
├── README.md
├── student_placement_portal_api_security_specification.md
├── StudentPlacementPortalBackend/       # Spring Boot REST API
└── student-placement-portal-frontend/    # React/Vite application
```

The backend is organized by feature (`auth`, `admin`, `college`, `company`, and `student`), each with its relevant controller/service/DAO/DTO code. The frontend separates routed pages, service clients, and reusable UI components.

## How the portal works

```mermaid
flowchart TD
    Visitor[Visitor] --> UI[React application]
    UI --> Login[Role-specific sign-in or registration]
    Login --> Auth[Spring Boot authentication API]
    Auth --> Verify{Credentials and selected role match?}
    Verify -- No --> Error[Generic authentication error]
    Verify -- Yes --> Tokens[Short-lived JWT and HttpOnly refresh cookie]
    Tokens --> Guard[Frontend route guard]
    Guard --> Dashboard[Role dashboard]
    Dashboard --> API[Role-protected REST API]
    API --> DB[(PostgreSQL)]

    Admin[Admin] -->|Approves| College[College account]
    College -->|Creates| Department[Departments]
    Company[Company] -->|Requests access| Access[College-company approval]
    College -->|Approves company| Access
    Company -->|Publishes| Job[Open job posting]
    Access -->|Approved access makes jobs visible| Job
    Job --> Student[Eligible student]
    Student -->|Uploads resume and applies| Application[Application]
    Company -->|Reviews, changes status, schedules interviews| Application
    Application -->|Status and interviews| Student
```

Frontend route guards improve navigation but are not the security boundary. The backend checks JWT roles and resource ownership for protected operations. Login requests from role-specific pages include the requested role; signing in with another role's credentials is rejected.

## Requirements and local setup

Requirements: Java 21, PostgreSQL, Maven (or the included Maven wrapper), and Node.js/npm.

### 1. Configure PostgreSQL and the backend

1. Create a PostgreSQL database named `student_placement_portal`.
2. Run the one-time SQL in [PostgreSQL initialization SQL](#postgresql-initialization-sql) below, or the equivalent schema in [`student_placement_portal_api_security_specification.md`](./student_placement_portal_api_security_specification.md).
3. In PowerShell:

   ```powershell
   Set-Location .\StudentPlacementPortalBackend
   if (-not (Test-Path .env)) { Copy-Item .env.example .env }
   ```

4. Fill in the local values in `StudentPlacementPortalBackend/.env`. Configure `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and a Base64-encoded random `JWT_SECRET` that decodes to at least 32 bytes. Set `FRONTEND_ORIGIN=http://localhost:5173` for local development.
5. To create the first administrator, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` before starting the API. The bootstrap process creates an admin only if that email is not already registered. Use a unique password of at least 12 characters with uppercase, lowercase, a number, and a symbol. Do not commit `.env` or share its contents.
6. Start the API from the backend directory:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

The API listens at `http://localhost:8080`. Resume PDFs are stored locally under `uploads/resumes` by default; `RESUME_STORAGE_DIRECTORY` can change this location. In production, use HTTPS, set `REFRESH_COOKIE_SECURE=true`, and configure `FRONTEND_ORIGIN` to the exact frontend origin.

### 2. Configure and run the frontend

In a second terminal:

```powershell
Set-Location .\student-placement-portal-frontend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
npm install
npm run dev
```

Open the Vite URL (normally `http://localhost:5173`). Vite proxies `/api` requests to `http://localhost:8080`. `VITE_API_BASE_URL` is a public browser setting; never put passwords, JWT secrets, or other credentials in frontend environment variables.

Role-specific pages:

| Page | URL |
|---|---|
| Student sign in / register | `/auth/login/student` · `/auth/register/student` |
| College sign in / register | `/auth/login/college` · `/auth/register/college` |
| Company sign in / register | `/auth/login/company` · `/auth/register/company` |
| Admin sign in | `/auth/login/admin` |

Admin registration is disabled. The admin login page is intentionally not linked from the public home page.

## Suggested end-to-end test sequence

1. Start PostgreSQL and the backend, then sign in at `/auth/login/admin` using the provisioned bootstrap account.
2. In Admin, approve an existing college or create a college account with `approval_status: "Approved"`.
3. Sign in as that college. Create a department and note the **College ID** and **Department ID** displayed in the dashboard.
4. Register/sign in as a company. Submit a college access request using the approved college's ID.
5. Sign back in as the college and approve the company's request.
6. As the company, create a job with a future application deadline, salary, job type, and required skills.
7. Register a student using the college ID. Verify the college, select a department, and complete registration.
8. Sign in as the student, upload a PDF resume (maximum 2 MB), add skills, browse jobs, run skill-gap analysis, and apply to the job.
9. Sign in as the company to view the applicant, download the submitted resume, update application status, and schedule/update an interview.
10. Sign in as the student again to see the updated application status and interview details.

Applications are limited to open, non-expired jobs visible to that student's college; the student's CGPA must meet the job minimum. Uploading the resume before applying ensures its URL is saved with the application.

## API reference

Base URL: `http://localhost:8080/api/v1` (the frontend uses `/api/v1` through the Vite proxy).

Unless noted otherwise, successful JSON endpoints return:

```json
{
  "success": true,
  "message": "A short result message",
  "data": {}
}
```

Send `Authorization: Bearer <accessToken>` to authenticated endpoints. The API derives the acting user/profile ID from the token; clients must not send another user's identity to claim ownership. Normal JSON property names are shown in `snake_case`. PDF download endpoints return the file rather than the JSON envelope.

### Authentication — `/auth`

| Method and route | Access | Request | Successful response |
|---|---|---|---|
| `POST /auth/register` | Public | `role`, `email`, `password`, plus role fields below | `201`; `data: {user_id, email, role}` |
| `POST /auth/login` | Public | `{email, password, role}`; role is `STUDENT`, `COLLEGE`, `COMPANY`, or `ADMIN` | `200`; `data: {accessToken, role, user_id, profile_id}` and refresh cookie |
| `POST /auth/refresh` | Refresh cookie | `{}` | `200`; `data: {accessToken}` and rotated refresh cookie |
| `POST /auth/logout` | Authenticated | `{}` | `200`; revokes refresh token and clears cookie |
| `PUT /auth/change-password` | Authenticated | `{current_password, new_password}` | `200`; confirmation, clears refresh cookie |

Registration examples:

```json
{
  "role": "STUDENT",
  "email": "student@example.com",
  "password": "StrongPassword@123",
  "student_name": "Aarav Sharma",
  "college_id": 1,
  "dept_id": 2,
  "phone_no": "9876543210",
  "graduation_year": 2027,
  "cgpa": 8.75
}
```

For `COLLEGE`, provide `college_name` and optionally `phone_no`/`address`. For `COMPANY`, provide `company_name` and optionally `website`, `contact_person`, `contact_phone`, and `company_description`. Admin accounts cannot self-register. Passwords must be at least 12 characters and include uppercase, lowercase, a number, and a symbol.

Role-specific login example:

```json
{
  "email": "student@example.com",
  "password": "StrongPassword@123",
  "role": "STUDENT"
}
```

If the credentials belong to another role, the API responds with `401` and the generic message `Email or password is incorrect`. The refresh token is an HttpOnly cookie; keep it in the browser's cookie jar rather than copying it into JavaScript.

### Public college lookup — `/colleges`

| Method and route | Access | Request | Successful response |
|---|---|---|---|
| `GET /colleges/verify?college_id=1` | Public | Query parameter `college_id` | College ID/name, approval status, and `departments` containing `dept_id` and `department_name` |

Example response data:

```json
{
  "college_id": 1,
  "college_name": "North Valley College",
  "approval_status": "Approved",
  "departments": [
    { "dept_id": 2, "college_id": 1, "department_name": "Computer Science" }
  ]
}
```

### Student — `/student` (role `STUDENT`)

| Method and route | Request | Successful response |
|---|---|---|
| `GET /student/profile` | None | Student profile, college/department IDs and names, placement status, skills, and resume URL |
| `PUT /student/profile` | `{student_name, phone_no, address, graduation_year, cgpa, linkedin_url, github_url}` | Updated profile |
| `POST /student/resume` | `multipart/form-data`, field `file` (PDF, max 2 MB) | `{resume_url: "/api/v1/student/resume/<uuid>"}` |
| `GET /student/resume/{resumeId}` | UUID from the student's resume URL | PDF download, only for the owning student |
| `POST /student/skills` | `{skill_name, proficiency_level}`; level: `Basic`, `Intermediate`, or `Advanced` | `201`; saved skill |
| `DELETE /student/skills` | `{skill_id}` | Deleted skill ID |
| `GET /student/jobs` | Optional query: `job_type`, `location`, `min_salary`, `search` | Array of eligible job details including `is_eligible` |
| `POST /student/jobs/skill-gap` | `{job_id}` | `{job_id, match_percentage, matched_skills, missing_skills}` |
| `POST /student/applications` | `{job_id}` | `201`; application with status and nested interviews |
| `GET /student/applications` | None | Array of applications and nested interviews |

Example job-filter request:

```text
GET /api/v1/student/jobs?job_type=Full-time&location=Mumbai&min_salary=600000&search=Java
```

### Company/recruiter — `/company` (role `COMPANY`)

| Method and route | Request | Successful response |
|---|---|---|
| `GET /company/profile` | None | Company ID, email, name, website, contact, and description |
| `PUT /company/profile` | `{company_name, website, contact_person, contact_phone, company_description}` | Updated profile |
| `POST /company/college-requests` | `{college_id}`; target college must be approved | `201`; college and `Pending` status |
| `GET /company/college-requests` | None | Array of college IDs/names and approval statuses |
| `GET /company/jobs` | None | This company's postings and application counts |
| `POST /company/jobs` | Job object below | `201`; created posting |
| `PUT /company/jobs` | `{job_id}` plus any fields to change | Updated posting; only this company's job can be changed |
| `DELETE /company/jobs` | `{job_id}` | Closes the posting; applications/history are retained |
| `POST /company/jobs/applicants` | `{job_id}` | Applicants with student profile, CGPA, skills, resume URL, and interviews |
| `PUT /company/applications/status` | `{app_id, application_status}` | Updated applicant/application; status `Offered` marks the student placed |
| `POST /company/interviews` | `{app_id, round_name, scheduled_at, meeting_link}` | `201`; scheduled interview |
| `PUT /company/interviews` | `{interview_id, status, feedback}` (at least one field) | Updated interview |
| `GET /company/applications/{applicationId}/resume` | Application ID | PDF download, only for the company that owns the job |

Create job example:

```json
{
  "job_title": "Backend Java Developer",
  "job_description": "Build scalable Spring Boot APIs.",
  "salary": 1200000,
  "job_type": "Full-time",
  "location": "Mumbai",
  "required_skills": ["Java", "Spring Boot", "PostgreSQL"],
  "min_cgpa": 7.5,
  "application_deadline": "2027-12-31T23:59:59Z"
}
```

Allowed job types: `Internship`, `Full-time`, `PPO`, `Part-time`. Application statuses: `Applied`, `Shortlisted`, `Interviewing`, `Offered`, `Rejected`. Interview statuses: `Scheduled`, `Completed`, `Cancelled`.

### College — `/college` (role `COLLEGE`)

Management endpoints require the college's `approval_status` to be `Approved`.

| Method and route | Request | Successful response |
|---|---|---|
| `GET /college/profile` | None | Profile including `college_id` and approval status |
| `GET /college/departments` | None | Departments including `dept_id` and `college_id` |
| `POST /college/departments` | `{department_name}` | `201`; created department |
| `DELETE /college/departments` | `{dept_id}` | Deleted department ID; fails if students use that department |
| `GET /college/companies` | None | Companies requesting access and their status |
| `PUT /college/companies/decision` | `{company_id, status}`; status `Approved` or `Rejected` | Updated access request |
| `GET /college/students` | Optional query: `dept_id`, `placement_status` (`Placed`/`Unplaced`) | Matching students in this college |
| `GET /college/analytics` | None | Student/placement totals, placement percentage, package statistics, and department breakdown |

### Admin — `/admin` (role `ADMIN`)

| Method and route | Request | Successful response |
|---|---|---|
| `GET /admin/colleges` | Optional query: `approval_status` (`Pending`, `Approved`, `Rejected`) | College records |
| `POST /admin/colleges` | `{email, password, college_name, phone_no, address, approval_status}` | `201`; created college and user account |
| `PUT /admin/colleges/decision` | `{college_id, approval_status}`; decision `Approved` or `Rejected` | Updated college and `approved_by` admin ID |
| `DELETE /admin/colleges` | `{college_id}` | Deleted ID; fails if the college has registered students |
| `GET /admin/analytics` | None | `total_colleges`, `total_companies`, `total_students`, `total_active_jobs`, `overall_placement_rate` |

## Testing the API from PowerShell

This example signs in to the Admin API, saves the access token, and calls the analytics endpoint. Replace the sample account with your provisioned admin credentials:

```powershell
$api = 'http://localhost:8080/api/v1'
$loginBody = @{
  email = 'admin@example.com'
  password = '<your-admin-password>'
  role = 'ADMIN'
} | ConvertTo-Json

$login = Invoke-RestMethod `
  -Uri "$api/auth/login" `
  -Method Post `
  -ContentType 'application/json' `
  -Body $loginBody `
  -SessionVariable PortalSession

$token = $login.data.accessToken
$headers = @{ Authorization = "Bearer $token" }

Invoke-RestMethod -Uri "$api/admin/analytics" -Headers $headers
```

For other protected routes, log in through the relevant role page/API and use that returned token. To refresh through PowerShell, reuse the saved cookie session:

```powershell
Invoke-RestMethod `
  -Uri "$api/auth/refresh" `
  -Method Post `
  -ContentType 'application/json' `
  -Body '{}' `
  -WebSession $PortalSession
```

## Validation commands

Run backend integration tests:

```powershell
Set-Location .\StudentPlacementPortalBackend
.\mvnw.cmd test
```

Run frontend lint and production build:

```powershell
Set-Location .\student-placement-portal-frontend
npm run lint
npm run build
```

## Security notes

- Backend endpoints are role-protected; company resources are checked against the authenticated company's ID.
- Admin is provisioned out-of-band and cannot self-register.
- Passwords are BCrypt-hashed; JWT access tokens are signed with the configured Base64 secret.
- Refresh tokens are HttpOnly cookies and are rotated during refresh. The access token is held in frontend memory.
- Resume uploads accept PDF files only, validate PDF magic bytes, and enforce a 2 MB limit.
- Never commit `.env` files or put secrets in `VITE_*` variables.

## PostgreSQL initialization SQL

Run this script once against a **new, empty** `student_placement_portal` database before starting the backend. It creates the PostgreSQL enum types, portal tables, application timestamp trigger, and indexes. Do not run it again on a database where these objects already exist.

```sql
-- ============================================================
-- STUDENT PLACEMENT PORTAL - POSTGRESQL INITIALIZATION SCRIPT
-- Architecture: Unified RBAC (Option 2)
-- ============================================================

-- 1. ENUM TYPES
CREATE TYPE user_role AS ENUM ('ADMIN', 'COLLEGE', 'COMPANY', 'STUDENT');
CREATE TYPE approval_status AS ENUM ('Pending', 'Approved', 'Rejected');
CREATE TYPE placement_status AS ENUM ('Unplaced', 'Placed');
CREATE TYPE skill_level AS ENUM ('Basic', 'Intermediate', 'Advanced');
CREATE TYPE job_type AS ENUM ('Internship', 'Full-time', 'PPO', 'Part-time');
CREATE TYPE job_status AS ENUM ('Open', 'Closed');
CREATE TYPE application_status AS ENUM ('Applied', 'Shortlisted', 'Interviewing', 'Offered', 'Rejected');
CREATE TYPE interview_status AS ENUM ('Scheduled', 'Completed', 'Cancelled');

-- 2. UNIFIED AUTHENTICATION TABLE (RBAC)
CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    role user_role NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. ADMIN, COLLEGE & DEPARTMENT
CREATE TABLE admins (
    admin_id SERIAL PRIMARY KEY,
    user_id INT UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL
);

CREATE TABLE colleges (
    college_id SERIAL PRIMARY KEY,
    user_id INT UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    approved_by INT REFERENCES admins(admin_id) ON DELETE SET NULL,
    college_name VARCHAR(255) NOT NULL,
    phone_no VARCHAR(20),
    address TEXT,
    approval_status approval_status NOT NULL DEFAULT 'Pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE departments (
    dept_id SERIAL PRIMARY KEY,
    college_id INT NOT NULL REFERENCES colleges(college_id) ON DELETE CASCADE,
    department_name VARCHAR(150) NOT NULL,
    UNIQUE (college_id, department_name)
);

-- 4. STUDENTS & SKILLS
CREATE TABLE students (
    student_id SERIAL PRIMARY KEY,
    user_id INT UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    college_id INT NOT NULL REFERENCES colleges(college_id) ON DELETE RESTRICT,
    dept_id INT NOT NULL REFERENCES departments(dept_id) ON DELETE RESTRICT,
    student_name VARCHAR(150) NOT NULL,
    phone_no VARCHAR(20),
    address TEXT,
    graduation_year INT NOT NULL,
    cgpa DECIMAL(4, 2) CHECK (cgpa >= 0.00 AND cgpa <= 10.00),
    resume_url TEXT,
    linkedin_url TEXT,
    github_url TEXT,
    placement_status placement_status NOT NULL DEFAULT 'Unplaced',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE student_skills (
    skill_id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES students(student_id) ON DELETE CASCADE,
    skill_name VARCHAR(100) NOT NULL,
    proficiency_level skill_level NOT NULL DEFAULT 'Basic',
    UNIQUE (student_id, skill_name)
);

-- 5. COMPANIES & COLLEGE APPROVALS
CREATE TABLE companies (
    company_id SERIAL PRIMARY KEY,
    user_id INT UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    company_name VARCHAR(255) NOT NULL,
    website TEXT,
    contact_person VARCHAR(150),
    contact_phone VARCHAR(20),
    company_description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE college_company_approvals (
    college_id INT NOT NULL REFERENCES colleges(college_id) ON DELETE CASCADE,
    company_id INT NOT NULL REFERENCES companies(company_id) ON DELETE CASCADE,
    status approval_status NOT NULL DEFAULT 'Pending',
    reviewed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (college_id, company_id)
);

-- 6. JOB POSTINGS, APPLICATIONS & INTERVIEWS
CREATE TABLE job_postings (
    job_id SERIAL PRIMARY KEY,
    company_id INT NOT NULL REFERENCES companies(company_id) ON DELETE CASCADE,
    job_title VARCHAR(200) NOT NULL,
    job_description TEXT NOT NULL,
    salary DECIMAL(12, 2),
    job_type job_type NOT NULL,
    location VARCHAR(150),
    required_skills TEXT[],
    min_cgpa DECIMAL(4, 2) DEFAULT 0.00 CHECK (min_cgpa >= 0.00 AND min_cgpa <= 10.00),
    application_deadline TIMESTAMP NOT NULL,
    job_status job_status NOT NULL DEFAULT 'Open',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE applications (
    app_id SERIAL PRIMARY KEY,
    student_id INT NOT NULL REFERENCES students(student_id) ON DELETE CASCADE,
    job_id INT NOT NULL REFERENCES job_postings(job_id) ON DELETE CASCADE,
    application_status application_status NOT NULL DEFAULT 'Applied',
    submitted_resume_url TEXT,
    applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (student_id, job_id)
);

CREATE TABLE interviews (
    interview_id SERIAL PRIMARY KEY,
    app_id INT NOT NULL REFERENCES applications(app_id) ON DELETE CASCADE,
    round_name VARCHAR(100) NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    meeting_link TEXT,
    status interview_status NOT NULL DEFAULT 'Scheduled',
    feedback TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. TRIGGER TO AUTO-UPDATE applications.updated_at
CREATE OR REPLACE FUNCTION update_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_applications_updated_at
BEFORE UPDATE ON applications
FOR EACH ROW
EXECUTE FUNCTION update_timestamp();

-- 8. INDEXES FOR PERFORMANCE
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_students_college_dept ON students(college_id, dept_id);
CREATE INDEX idx_jobs_company_status ON job_postings(company_id, job_status);
CREATE INDEX idx_jobs_min_cgpa ON job_postings(min_cgpa);
CREATE INDEX idx_applications_student ON applications(student_id);
CREATE INDEX idx_applications_job ON applications(job_id);
CREATE INDEX idx_interviews_app ON interviews(app_id);
```
