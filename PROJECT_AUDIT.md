# Project Audit — PlaceMe (Campus 2 Corporate)

**Audit Date:** 2026-12-12  
**Project Root:** `C:\Users\mande\Desktop\PlaceMe_Mks-main\PlaceMe_Mks-main`

---

## 1. Architecture & Technology Stack

PlaceMe is a three-tier full-stack campus placement portal consisting of:

- **Backend:** Java 17, Spring Boot 3.2.5 (Web, Data JPA, Security, Validation), JJWT 0.12.5, Lombok, Maven (`backend/`).
- **Database:** MySQL 8 (`mysql:8.4` in Docker, `mysql-connector-j` runtime driver), managed via Hibernate JPA (`ddl-auto=update`).
- **Frontend:** React 18 (`^18.3.1`), Vite (`^5.3.0`), React Router DOM (`^6.24.0`), Axios (`^1.7.2`), vanilla CSS (`frontend/`).
- **Containerization / Reverse Proxy:** Dockerfiles for backend (multi-stage Maven -> JRE 17) and frontend (multi-stage Node 20 -> Nginx Alpine), orchestrated via `docker-compose.yml` with Nginx proxying `/api/*` to `backend:8080`.
- **CI:** GitHub Actions (`.github/workflows/ci.yml`) building backend (`mvn -B -f backend/pom.xml -DskipTests package`) and frontend (`npm install && npm run build`).

---

## 2. Entry Points & Module Inventory

### Backend (`backend/src/main/java/com/c2c/placeme/`)
- **Main Application:** `PlaceMeApplication.java` (`@SpringBootApplication`)
- **Configuration:**
  - `config/SecurityConfig.java` — Stateless JWT security filter chain, BCrypt password encoder, CORS configuration.
  - `config/DataSeeder.java` — Seeds 3 users (`admin@c2c.io`, `priya@c2c.io`, `hr@infy.com`) and 3 sample jobs when `users.count() == 0`.
  - `src/main/resources/application.properties` — Server port `8080`, MySQL datasource config, JPA settings, JWT secret & expiration.
- **Security:**
  - `security/JwtService.java` — HMAC-SHA JWT issuing and parsing.
  - `security/JwtAuthFilter.java` — `OncePerRequestFilter` parsing `Bearer <token>` and populating `SecurityContextHolder`.
- **Models & Repositories:**
  - `model/User.java`, `repository/UserRepository.java` — Roles: `STUDENT`, `RECRUITER`, `ADMIN`.
  - `model/Job.java`, `repository/JobRepository.java` — Job listings with skills CSV, `minCgpa`, `ctcLakhs`.
  - `model/Application.java`, `repository/ApplicationRepository.java` — Unique `(student_id, job_id)` constraint; statuses: `APPLIED`, `SHORTLISTED`, `REJECTED`, `OFFERED`.
- **DTOs, Services & Controllers:**
  - `dto/Dtos.java` — Records for signup, login, auth response, job creation, apply request, and nested summaries.
  - `service/AuthService.java`, `controller/AuthController.java`
  - `service/JobService.java`, `controller/JobController.java`
  - `service/ApplicationService.java`, `controller/ApplicationController.java`
  - `controller/ErrorAdvice.java` — Global exception handler.

### Frontend (`frontend/src/`)
- **Entry:** `index.html`, `src/main.jsx`, `src/App.jsx`, `src/styles.css`
- **Services:** `src/services/api.js` (Axios instance at `/api` with JWT request interceptor)
- **Components:** `src/components/NavBar.jsx`
- **Pages:** `Home.jsx`, `Jobs.jsx`, `Login.jsx`, `Signup.jsx`, `MyApplications.jsx`, `PostJob.jsx`, `Applicants.jsx`
- **Static Assets:** `public/avatar.svg`, `public/seal.svg`

---

## 3. API Endpoints & Frontend-Backend Communication

| Method | Endpoint | Auth / Roles | Purpose | Frontend Caller |
|--------|----------|--------------|---------|-----------------|
| `POST` | `/api/auth/signup` | Public | Register user & return JWT | `Signup.jsx` -> `auth.signup` |
| `POST` | `/api/auth/login` | Public | Authenticate & return JWT | `Login.jsx` -> `auth.login` |
| `GET` | `/api/jobs` | Public | List all jobs | `Jobs.jsx` -> `jobs.list` |
| `GET` | `/api/jobs/{id}` | Authenticated (bug: intended public) | Get single job detail | `Applicants.jsx` -> `jobs.get` |
| `POST` | `/api/jobs` | `RECRUITER`, `ADMIN` | Create a job posting | `PostJob.jsx` -> `jobs.create` |
| `POST` | `/api/applications` | `STUDENT` | Apply to a job | `Jobs.jsx` -> `applications.apply` |
| `GET` | `/api/applications/mine` | `STUDENT` | List student's applications | `MyApplications.jsx` -> `applications.mine` |
| `GET` | `/api/applications/job/{jobId}` | `RECRUITER`, `ADMIN` | List applicants for a job | `Applicants.jsx` -> `applications.forJob` |

- **Local Dev Proxy:** `frontend/vite.config.js` proxies `/api` to `http://localhost:8080`.
- **Docker Proxy:** `frontend/nginx.conf` proxies `/api/` to `http://backend:8080/api/`.

---

## 4. Implemented vs. Partially Implemented Features

### Implemented
- User signup and login with BCrypt password hashing and stateless JWT authentication.
- Automatic seeding of demo Admin, Student, Recruiter accounts and 3 sample jobs.
- Public job listing with client-side search/filter by title, company, and skills.
- Recruiter/Admin job creation (`PostJob.jsx` -> `POST /api/jobs`).
- Student job application (`Jobs.jsx` -> `POST /api/applications`) with duplicate prevention.
- Student application history view (`MyApplications.jsx`).
- Recruiter/Admin applicant viewer per job (`Applicants.jsx`).

### Partially Implemented / Missing Capabilities
- **Application Status Updates:** `Application.Status` defines `APPLIED`, `SHORTLISTED`, `REJECTED`, `OFFERED`, and `JobRepository` has `findByCompanyIgnoreCase` / `findByMinCgpaLessThanEqual`, which are not yet exposed via API endpoints or UI controls (training starter baseline).
- **Automated Test Suite:** `backend/src/test` does not exist despite `spring-boot-starter-test` in `pom.xml`; no frontend tests or linting scripts exist.
- **Health Endpoint:** `SecurityConfig` permits `/actuator/health`, but `spring-boot-starter-actuator` is missing from `pom.xml`, causing `/actuator/health` to fail.

---

## 5. Issues, Bugs & Configuration Problems Identified

### Critical / Security Issues
1. **Privilege Escalation on Signup (`AuthService.java`):** `POST /api/auth/signup` accepts any `User.Role` from the request body, allowing an unauthenticated attacker to register with `"role": "ADMIN"`.
2. **Hardcoded JWT Secret (`application.properties`):** `placeme.jwt.secret` is hardcoded with no environment variable placeholder (`${JWT_SECRET:...}`), and `JwtService` calls `secret.getBytes()` without `StandardCharsets.UTF_8`.
3. **Permissive `/api/jobs` Security Rule (`SecurityConfig.java`):** `.requestMatchers("/api/jobs").permitAll()` permits `POST /api/jobs` at the HTTP filter level (relying only on `@PreAuthorize`, which returns 403/500 instead of 401 for unauthenticated requests), while `GET /api/jobs/{id}` is missing from `.permitAll()`.
4. **Hardcoded Credentials in `docker-compose.yml`:** MySQL passwords/users are hardcoded without env var substitution; no `.env.example` exists.
5. **Hardcoded CORS Origin (`SecurityConfig.java`):** Only `http://localhost:5173` is allowed, with no configuration property for other hosts/ports.

### Backend Bugs & Missing Error Handling
6. **Missing Validation on `ApplyRequest` (`Dtos.java` & `ApplicationController.java`):** `jobId` lacks `@NotNull` and `apply()` lacks `@Valid`, causing a 500 `InvalidDataAccessApiUsageException` if `jobId` is null.
7. **Incomplete `ErrorAdvice.java`:** Validation errors (`MethodArgumentNotValidException`), malformed JSON (`HttpMessageNotReadableException`), access denied (`AccessDeniedException` / `AuthorizationDeniedException`), and DB integrity violations (`DataIntegrityViolationException`) are not formatted into `{"error": "..."}` JSON expected by the frontend.
8. **Missing Actuator Dependency (`pom.xml`):** `/actuator/health` is referenced in `SecurityConfig.java` but `spring-boot-starter-actuator` is missing, preventing container health checks.

### Frontend Bugs & UX Gaps
9. **Stale `NavBar.jsx` Auth State:** `NavBar` is rendered outside `<Routes>` and only uses `useNavigate()` (which does not re-render on route changes in React Router v6). After logging in, signing up, or logging out, the navigation links and button remain stale until a full browser reload.
10. **Unhandled API Errors in Pages:** `Jobs.jsx` (`jobsApi.list()`) and `MyApplications.jsx` (`applications.mine()`) lack `.catch()` handlers, silently failing or showing misleading empty states on network/auth errors.
11. **Missing Catch-All Route (`App.jsx`):** Unknown URLs render a blank area below the navbar.
12. **Missing Form Validation Attributes (`Login.jsx`, `Signup.jsx`):** Email/password inputs lack `type="email"` and `required` attributes.

### Build, Dependency & Docker Issues
13. **Missing `.dockerignore` files:** Root, `backend/`, and `frontend/` lack `.dockerignore`, risking copying `target/`, `node_modules/`, or `.env` into Docker build contexts.
14. **Missing Docker Healthchecks & Service Gating (`docker-compose.yml`):** `backend` has no healthcheck and `frontend` does not wait for `backend` to be healthy.
15. **Missing `frontend/node_modules` & `package-lock.json`:** Frontend dependencies have not been installed locally yet.
