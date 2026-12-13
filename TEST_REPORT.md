# PlaceMe Test Report

**Test Date:** 2026-12-12  
**Environment:** Windows 11, OpenJDK 17.0.21.1, Apache Maven 3.10.2, Node.js v26.15.0, npm 11.21.3, MySQL Server 8.0.45

---

## 1. Backend Automated Tests (`mvn -B -o -f backend/pom.xml test`)

- **Test Suite:** `com.c2c.placeme.PlaceMeIntegrationTest` (Spring Boot `@SpringBootTest` + `MockMvc` + H2 MySQL-mode DB)
- **Result:** **6 / 6 PASSED** (`Failures: 0, Errors: 0, Skipped: 0`, Time: `28.48 s`)
- **Cases Verified:**
  1. `healthEndpointIsUp` — `GET /actuator/health` returns `200 OK` with `{"status":"UP"}`.
  2. `publicJobsListAndDetailAreAccessible` — `GET /api/jobs` returns seeded jobs (`>= 3`), `GET /api/jobs/1` returns `200 OK` publicly.
  3. `signupRejectsAdminEscalationAndValidatesInput` — `POST /api/auth/signup` with `role: "ADMIN"` returns `400 Bad Request` (`Admin self-registration is not allowed`); password `< 6` chars returns `400 Bad Request`.
  4. `signupAndLoginFlowWorks` — `STUDENT` signup returns JWT, duplicate email returns `400`, invalid login password returns `400`.
  5. `rbacAndJobApplicationWorkflowEndToEnd` — Anonymous `POST /api/jobs` returns `401`; `STUDENT` `POST /api/jobs` returns `403`; `RECRUITER` `POST /api/jobs` returns `200`; null `jobId` on `POST /api/applications` returns `400`; `RECRUITER` apply returns `403`; `STUDENT` apply returns `200`; duplicate apply returns `400`; `GET /api/applications/mine` and `GET /api/applications/job/{id}` return expected records.
  6. `adminPermissionsInvalidTokenValidationAndCors` — `ADMIN` can post jobs and view applicants but gets `403` on `/api/applications`; `MENTOR` (`mentor@c2c.in`) gets `403` on `/api/jobs` POST and `/api/applications` POST; out-of-range CGPA/negative CTC rejected (`400`); tampered JWT returns `401`; CORS preflight for `http://localhost:5173` succeeds.

---

## 2. Build Verification

| Component | Command | Result | Output Summary |
|-----------|---------|--------|----------------|
| Backend JAR | `mvn -B -f backend/pom.xml -DskipTests package` | **PASSED** | `backend/target/placeme-0.0.1-SNAPSHOT.jar` built cleanly |
| Frontend Bundle | `npm --prefix frontend run build` | **PASSED** | `dist/index.html`, CSS (`4.62 kB`), JS (`236.24 kB`) built in `2.73s` |
| Docker Compose YAML | `docker compose config --quiet` (base & dev override) | **PASSED** | Exit code `0` for `docker-compose.yml` and `docker-compose.dev.yml` |
| Docker Image Pull/Build | `docker compose up --build -d` | **BLOCKED (Network)** | Docker Hub pulls failed on host network (`short read ... unexpected EOF` on `mysql:8.4`; `connectex: An established connection was aborted` on `nginx:alpine`) |

---

## 3. Live Database, API & Security Verification (MySQL 8.0.45 + Spring Boot)

- **Database:** Local `mysqld 8.0.45` running on port `3306`, schema `placeme`, user `placeme`.
- **Schema & Seed Verification:** Tables `users`, `jobs`, `applications` auto-created by Hibernate; 3 seeded users (`admin@c2c.io`, `priya@c2c.io`, `hr@infy.com`) and 3 seeded jobs verified via `mysql.exe`.
- **Live HTTP Probes:**
  - `GET http://localhost:8080/actuator/health` -> `200 OK` `{"status":"UP"}`
  - `GET http://localhost:5173/api/jobs` (Vite proxy -> Backend -> MySQL) -> `200 OK`
  - `GET http://localhost:8080/api/jobs/1` -> `200 OK`
  - `POST http://localhost:8080/api/jobs` (unauthenticated) -> `401 Unauthorized`
  - `POST http://localhost:8080/api/auth/signup` with `"role":"ADMIN"` -> `400 Bad Request` (`{"error":"Admin self-registration is not allowed"}`)

---

## 4. End-to-End Browser UI Verification (`http://localhost:5173/`)

All 10 interactive browser flows passed with **0 console errors** and **0 failed network requests**:

1. **Home Page (`/`)**: Loaded `200 OK`, rendered hero card, `avatar.svg`, `seal.svg`, and "View jobs" button.
2. **Jobs & Search (`/jobs`)**: Rendered seeded jobs; typing `Infosys` filtered to 1 card; clearing restored all 3 cards.
3. **Student Login (`/login`)**: Submitted `priya@c2c.io` / `pass1234`, redirected to `/jobs`, and `NavBar` updated immediately without page reload to show `My Applications` and `Logout (Priya Student · STUDENT)`.
4. **Apply Flow (`/jobs`)**: Clicked `Apply` on `SDE-1 Backend`; `Applied!` banner appeared and button disabled as `Applied`.
5. **My Applications (`/applications`)**: Displayed `SDE-1 Backend · Infosys` with `APPLIED` badge.
6. **Logout**: Redirected to `/login` and `NavBar` immediately reverted to `Login` and `Sign up`.
7. **Recruiter Login (`/login`)**: Logged in as `hr@infy.com` / `pass1234`; `NavBar` updated immediately to show `Post a Job` and `Logout (Infosys HR · RECRUITER)`.
8. **View Applicants (`/jobs/1/applicants`)**: Displayed `Priya Student · priya@c2c.io` (`APPLIED`).
9. **Post a Job (`/post-job`)**: Submitted `DevOps Engineer · C2C Cloud` (`docker,linux`, min CGPA `7.0`, CTC `11L`), redirected to `/jobs` where the new job rendered and persisted in MySQL `jobs` table (`id=4`).
10. **404 Fallback (`/nonexistent`)**: Rendered `Page not found` card with `Go Home` link.

---

## 5. Dependency Audit Notes

- `npm audit` in `frontend/` reports 4 advisories (2 moderate, 2 high) in `vite`/`esbuild` (dev/build-time only) and `react-router-dom` v6 (upstream fix requires breaking major upgrade to v7).
