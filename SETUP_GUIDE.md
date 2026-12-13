# PlaceMe Setup Guide

## 1. Project Architecture

PlaceMe is a campus placement portal built with a three-tier architecture:

- **Frontend (`frontend/`)**: React 18 SPA bundled with Vite, routing via React Router v6, and HTTP requests via Axios (`/api/*`).
- **Backend (`backend/`)**: Java 17 Spring Boot 3.2.5 REST API with Spring Security (stateless JWT), Spring Data JPA (Hibernate), Bean Validation, and Spring Boot Actuator (`/actuator/health`).
- **Database**: MySQL 8 (`mysql:8.4` in Docker, or local MySQL 8.0+). Hibernate auto-creates/updates tables (`users`, `jobs`, `applications`) on startup and `DataSeeder` seeds initial accounts and sample jobs if the `users` table is empty.

---

## 2. Required Software

### Option A: Docker (Recommended)
- **Docker Desktop** (includes Docker Engine and Docker Compose v2+)
- **Git** (optional, for version control)

### Option B: Local Development (Without Docker)
- **Java Development Kit (JDK) 17** (e.g., Eclipse Temurin 17)
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- **MySQL Server 8.0+**

---

## 3. Environment Configuration

1. Review `.env.example` at the repository root.
2. Optionally copy `.env.example` to `.env` and customize values:
   ```powershell
   Copy-Item .env.example .env
   ```
3. Key environment variables:
   - `DB_URL`: JDBC connection string for MySQL (defaults to `jdbc:mysql://localhost:3306/placeme?useSSL=false&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true`)
   - `DB_USER` / `DB_PASS`: MySQL credentials (default `placeme` / `placeme`)
   - `JWT_SECRET`: HMAC-SHA256 signing key (minimum 32 bytes; must be replaced with a strong random secret in production)
   - `JWT_EXPIRATION_MS`: Token lifetime in milliseconds (default `3600000` = 1 hour)
   - `CORS_ALLOWED_ORIGINS`: Comma-separated allowed browser origins (default `http://localhost:5173,http://127.0.0.1:5173`)
   - `SERVER_PORT`: Backend port (default `8080`)

> **Security Note:** Never commit `.env` or production secrets to Git. `.env` is ignored in `.gitignore` and `.dockerignore`.

---

## 4. Database Setup (Local Without Docker)

1. Start your local MySQL 8 service (on Windows PowerShell as Administrator if stopped):
   ```powershell
   Start-Service MYSQL80
   ```
2. Create the `placeme` database and `placeme` user (or update `DB_URL`, `DB_USER`, `DB_PASS` to match your existing MySQL user):
   ```sql
   CREATE DATABASE IF NOT EXISTS placeme;
   CREATE USER IF NOT EXISTS 'placeme'@'localhost' IDENTIFIED BY 'placeme';
   GRANT ALL PRIVILEGES ON placeme.* TO 'placeme'@'localhost';
   FLUSH PRIVILEGES;
   ```
3. Hibernate (`spring.jpa.hibernate.ddl-auto=update`) automatically creates/updates the schema (`users`, `jobs`, `applications`) on backend startup, and `DataSeeder` seeds demo accounts and 3 jobs when `users` is empty.

---

## 5. Running Without Docker (Local Development)

### Step 1: Install Dependencies & Run Tests
Backend tests use an in-memory H2 database (`test` profile) so they run without requiring MySQL:
```powershell
mvn -B -f backend/pom.xml test
```

Install frontend dependencies:
```powershell
cd frontend
npm install
```

### Step 2: Start Backend
From the project root:
```powershell
mvn -f backend/pom.xml spring-boot:run
```
Backend runs on `http://localhost:8080` (health check: `http://localhost:8080/actuator/health`).

### Step 3: Start Frontend
In a separate terminal:
```powershell
cd frontend
npm run dev
```
Frontend runs on `http://localhost:5173` and proxies `/api/*` to `http://localhost:8080` via `vite.config.js`.

### Step 4: Production Build (Local)
```powershell
mvn -B -f backend/pom.xml package
cd frontend && npm run build
```

---

## 6. Seeded Demo Accounts

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@c2c.io` | `admin123` |
| Student | `priya@c2c.io` | `pass1234` |
| Recruiter | `hr@infy.com` | `pass1234` |

---

## 7. Application & API URLs

- **Frontend UI:** `http://localhost:5173`
- **Backend API Base:** `http://localhost:8080/api`
- **Backend Health Check:** `http://localhost:8080/actuator/health`

### REST Endpoints
- `POST /api/auth/signup` — Register `STUDENT` or `RECRUITER` (returns JWT)
- `POST /api/auth/login` — Authenticate and receive JWT
- `GET /api/jobs` — List all open jobs (public)
- `GET /api/jobs/{id}` — Get job detail (public)
- `POST /api/jobs` — Create job (`RECRUITER` / `ADMIN`)
- `POST /api/applications` — Apply to job (`STUDENT`)
- `GET /api/applications/mine` — View own applications (`STUDENT`)
- `GET /api/applications/job/{jobId}` — View applicants for a job (`RECRUITER` / `ADMIN`)

---

## 8. Known Limitations

- Application status transitions (`SHORTLISTED`, `REJECTED`, `OFFERED`) and server-side job filtering (`findByCompanyIgnoreCase`, `findByMinCgpaLessThanEqual`) exist at the model/repository layer as starter scaffolding and are not yet exposed as REST endpoints or UI actions.
- Schema management uses Hibernate `ddl-auto=update` rather than Flyway/Liquibase migrations.
- `frontend` dev/build tooling has upstream advisory notices in `vite` (dev-only) and `react-router-dom` v6 (major v7 upgrade required to clear).
