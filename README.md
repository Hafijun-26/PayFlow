# PayFlow – Employee Payroll Management System

PayFlow is a Java 21, Spring Boot, MySQL, and React application for employee and payroll management. This repository is being implemented in phases; the sections below track the current verified state.

## Project layout

- `backend/` – Spring Boot REST API (Maven)
- `frontend/` – React, React Router, and Vite web application
- `.env.example` – local configuration template; it is not loaded automatically by Spring Boot

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 20.19+ or 22.12+
- MySQL 8.0+

## Local configuration

Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` in the backend process environment before starting Spring Boot. Spring Boot does not load `.env` files automatically. If using a `.env` file for Vite, place it at the repository root (the Vite config sets `envDir: '..'`); Vite reads `VITE_API_BASE_URL` from there. Keep real credentials and secrets out of tracked files. Create a MySQL user and database with permissions matching the database variables. `VITE_API_BASE_URL` configures the frontend API origin (default `http://localhost:8080`). The API uses `ddl-auto: validate`.

## Run

```powershell
cd backend
mvn spring-boot:run
```

In a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

## Authentication API

All endpoints use JSON. Authenticated requests send `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Create an EMPLOYEE account. Role fields from clients are ignored; public registration cannot grant ADMIN or HR. |
| `POST` | `/api/auth/login` | Public | Validate email and password; returns a signed JWT and safe user summary. |
| `POST` | `/api/admin/hr-users` | ADMIN | Create an HR account. The assigned role is always HR. |
| `POST` | `/api/departments` | ADMIN, HR | Create a department. |
| `GET` | `/api/departments` | ADMIN, HR | List departments with pagination and sorting. |
| `GET`, `PUT`, `DELETE` | `/api/departments/{id}` | ADMIN, HR | Read, update, or delete a department. Departments with employees cannot be deleted. |
| `POST` | `/api/employees` | ADMIN, HR | Create an employee and assign a department. |
| `GET` | `/api/employees` | ADMIN, HR | Search employees by `q`, `name`, `email`, `employeeCode`, and/or `departmentId`, with pagination and sorting. |
| `GET`, `PUT`, `DELETE` | `/api/employees/{id}` | ADMIN, HR | Read, update, or delete an employee. |
| `GET` | `/api/employees/me` | EMPLOYEE | View the employee profile linked to the authenticated account. |
| `POST` | `/api/payroll/generate` | ADMIN, HR | Generate one employee's payroll for a month/year with allowance and deduction line items. |
| `GET` | `/api/payroll` | ADMIN, HR | Search all payroll records by employee/period with pagination and sorting. |
| `GET` | `/api/payroll/{id}` | ADMIN, HR | Read payroll details. |
| `PATCH` | `/api/payroll/{id}/status` | ADMIN, HR | Set tracking status to `GENERATED` or `PAID` (no bank integration). |
| `GET` | `/api/payroll/my` | EMPLOYEE | View only the authenticated employee's payroll history. |
| `GET` | `/api/payroll/my/{id}` | EMPLOYEE | View only the authenticated employee's payroll details. |
| `GET` | `/api/payslips/{id}/pdf` | ADMIN, HR, owning EMPLOYEE | Download a generated PDF payslip; employees can access only their own. |
| `GET` | `/api/dashboard/admin?year=2026&month=12` | ADMIN, HR | Database-backed employee/department totals, selected-period net payroll expenditure and status counts, recent payroll activity, and six monthly net expenditure totals ending with the selected period. `year` (2000–2100) and `month` (1–12) are required. |
| `GET` | `/api/dashboard/employee` | EMPLOYEE | View the signed-in employee's linked profile summary, latest payroll/net salary, and up to five own recent payroll records. |

Request bodies:

```json
{"email":"employee@example.com","password":"use-a-strong-password","fullName":"Example Employee"}
```

```json
{"email":"employee@example.com","password":"use-a-strong-password"}
```

Login returns `accessToken`, `tokenType`, `expiresInSeconds`, and a user summary. Passwords and password hashes are never returned. Invalid credentials return 401; missing/invalid bearer tokens return 401; insufficient roles return 403. Duplicate account email returns 409.

Employee and department list responses include a stable `content` array plus `page`, `size`, `numberOfElements`, `totalElements`, `totalPages`, `first`, `last`, and `empty` metadata. Page size is capped at 100. Sort fields are validated against the supported fields for each resource.

The API seeds the ADMIN, HR, and EMPLOYEE role records at startup. There is intentionally no public or unauthenticated ADMIN creation route. To create or reset the initial administrator, run the backend in a trusted deployment environment with `APP_ADMIN_PROVISIONING_ENABLED=true` and `APP_ADMIN_PROVISIONING_PASSWORD` supplied through the process environment or secret manager. Provisioning targets `admin@payflow.com`; an existing ADMIN at that email has only its password hash updated, and a missing account is created. The password is encoded with the configured BCrypt encoder and must be at least 12 characters (and at most 72 UTF-8 bytes for BCrypt). `APP_ADMIN_PROVISIONING_FULL_NAME` is optional when creating the account; it defaults to `PayFlow Administrator`. Provisioning refuses to change an existing non-ADMIN account at the target email. The flag defaults to false. Disable provisioning after the intended operation; each enabled startup will apply the supplied password to the target ADMIN. ADMIN users can create HR accounts through the endpoint above.

## Frontend

The React application uses the backend routes documented above. Start the API, then run `npm install` and `npm run dev` from `frontend/`. Vite reads `VITE_API_BASE_URL` from the repository root `.env` file; set it to the API origin if it differs from `http://localhost:8080`. Authenticated sessions keep the bearer token in `sessionStorage` and clear it on expiry or an API 401 response. Payroll status filtering applies to records on the current server page because the payroll history API does not accept a status query parameter.

## Security configuration

- Set `JWT_SECRET` in the environment to a unique secret with at least 32 bytes. Do not use the example value as a real secret.
- Configure `CORS_ALLOWED_ORIGIN` to the exact React origin (default `http://localhost:5173`).
- Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in the environment for MySQL. Tests override the datasource with isolated H2.
- API sessions are stateless. Passwords are hashed with BCrypt.

## Implementation status

- Phase 1 – project setup: backend and frontend project configuration created.
- Phase 2 – backend foundation: entities, repositories, DTOs, validation, and global exception handling implemented and verified.
- Phase 3 – authentication and security: registration, login, BCrypt, JWT, role authorization, CORS, and security error responses implemented and verified.
- Phase 4 – employee and department APIs: CRUD, search, pagination, sorting, role permissions, and deletion safeguards implemented and verified.
- Phase 5 – payroll: transactional monthly payroll, salary components, history, status tracking, employee-owned payslips, and PDF downloads implemented and verified.
- Phase 6 – dashboard API: role-scoped manager aggregates and employee summaries backed by database queries; verified with the full backend suite.
- Phase 7 – frontend: authentication, role-aware dashboards, employee and department management, payroll generation/history/details, and PDF payslip download; verified with the Vite production build.
