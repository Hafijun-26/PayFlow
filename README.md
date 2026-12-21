# PayFlow – Employee Payroll Management System

PayFlow is a full-stack employee payroll management application that helps organizations manage employees, departments, payroll processing, and payslips through a role-based web interface.

## Features

- **Authentication & Authorization:** Secure login and registration using JWT and BCrypt password hashing.
- **Role-Based Access:** Separate permissions for Admin, HR, and Employee users.
- **Employee Management:** Create, view, update, delete, search, and manage employee records.
- **Department Management:** Create and manage departments and employee assignments.
- **Payroll Processing:** Generate monthly payroll with allowances and deductions.
- **Payroll History:** View payroll records and track payment status.
- **PDF Payslips:** Generate and download employee payslips.
- **Dashboards:** Role-specific dashboards with employee and payroll summaries.
- **Data Protection:** Employees can access only their own payroll information.

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.5 |
| Security | Spring Security, JWT, BCrypt |
| Frontend | React, TypeScript, Vite |
| Database | MySQL 8 |
| ORM | Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| Build Tools | Maven, npm |
| Testing | JUnit, Spring Boot Test, H2 |

## Project Structure

```text
PayFlow/
├── backend/
│   ├── src/main/java/
│   ├── src/main/resources/
│   ├── src/test/
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── package.json
│   └── vite.config.ts
├── .env.example
├── .gitignore
└── README.md
```

## Prerequisites

Install the following before running the project:

- Java JDK 21
- Maven 3.9+
- Node.js 20.19+ or 22.12+
- MySQL 8.0+

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/Hafijun-26/PayFlow.git
cd PayFlow
```

### 2. Configure MySQL

Create a MySQL database named `payflow` and configure a MySQL user with the required database permissions.

### 3. Configure backend environment variables

Set these variables in your terminal environment before starting the backend:

```text
DB_URL=jdbc:mysql://localhost:3306/payflow?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
JWT_SECRET=your_unique_secret_of_at_least_32_bytes
```

Never commit real passwords or JWT secrets to GitHub.

### 4. Start the backend

```bash
cd backend
mvn spring-boot:run
```

The backend API runs at:

`http://localhost:8080`

### 5. Start the frontend

Open a second terminal:

```bash
cd PayFlow/frontend
npm install
npm run dev
```

The frontend runs at:

`http://localhost:5173`

If your API uses a different address, configure `VITE_API_BASE_URL` in a root-level `.env` file.

## Initial Admin Account

The application does not provide public Admin registration.

The initial administrator can be provisioned through the backend using these environment variables in a trusted local or deployment environment:

```text
APP_ADMIN_PROVISIONING_ENABLED=true
APP_ADMIN_PROVISIONING_PASSWORD=your_strong_password
```

The default administrator email is `admin@payflow.com`.

Disable provisioning after the intended operation. Never publish administrator credentials.

## Testing

Run backend tests:

```bash
cd backend
mvn test
```

Build the frontend:

```bash
cd frontend
npm install
npm run build
```

## Security

- JWT-based stateless authentication.
- BCrypt password hashing.
- Role-based endpoint authorization.
- Employee-specific data access restrictions.
- Environment-based database credentials and JWT secrets.
- No public endpoint for creating Admin accounts.

## Author

**Hafijun H**

- GitHub: [Hafijun-26](https://github.com/Hafijun-26)
- LinkedIn: [Hafijun H](https://www.linkedin.com/in/hafijun-h/)

---

*PayFlow – Simplifying Employee and Payroll Management.*
