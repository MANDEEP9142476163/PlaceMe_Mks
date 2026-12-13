# PlaceMe Docker Guide

## 1. Container Architecture

`docker-compose.yml` manages three services on a dedicated `placeme_net` bridge network:

1. **`mysql`** (`mysql:8.4`)
   - Persists data in the named volume `mysql_data` (`/var/lib/mysql`).
   - Exposes port `3306` (configurable via `MYSQL_PORT`).
   - Health-checked via `mysqladmin ping`.
2. **`backend`** (`./backend/Dockerfile`)
   - Multi-stage build (`maven:3.9-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine`).
   - Runs as non-root `app` user.
   - Waits for `mysql` to become `healthy`.
   - Health-checked via `GET http://127.0.0.1:8080/actuator/health`.
   - Exposes port `8080` (configurable via `BACKEND_PORT`).
3. **`frontend`** (`./frontend/Dockerfile`)
   - Multi-stage build (`node:20-alpine` -> `nginx:alpine`).
   - Serves the compiled React SPA and proxies `/api/*` to `http://backend:8080/api/` via `frontend/nginx.conf`.
   - Waits for `backend` to become `healthy`.
   - Exposes port `80` mapped to host `5173` (configurable via `FRONTEND_PORT`).

---

## 2. Configuration

Copy `.env.example` to `.env` if you want to customize ports, database credentials, or JWT secrets:
```powershell
Copy-Item .env.example .env
```
If `.env` is not present, `docker-compose.yml` falls back to safe local development defaults (`placeme` / `placeme`).

> **Note:** On Windows, ensure the local `MYSQL80` service is stopped if using default port `3306` for Docker MySQL, or set `MYSQL_PORT=3307` in `.env`.

---

## 3. Running with Docker (Production-Style Build)

### Build and Start All Services
```powershell
docker compose up --build -d
```

### Check Container Status & Health
```powershell
docker compose ps
```

### View Logs
```powershell
docker compose logs -f
docker compose logs -f backend
```

### Application URLs
- **Frontend UI:** `http://localhost:5173`
- **Backend API:** `http://localhost:8080/api`
- **Backend Health:** `http://localhost:8080/actuator/health`
- **Frontend-proxied API:** `http://localhost:5173/api/jobs`

---

## 4. Development Mode with Frontend Hot Reload

Use `docker-compose.dev.yml` alongside `docker-compose.yml` to run the Vite dev server with bind-mounted source files and instant HMR while keeping MySQL and the Spring Boot backend in containers:

```powershell
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

---

## 5. Stopping, Restarting & Cleanup

- **Stop containers (preserve database volume):**
  ```powershell
  docker compose stop
  ```
- **Restart services:**
  ```powershell
  docker compose restart
  ```
- **Stop and remove containers/network (database data in `mysql_data` is preserved):**
  ```powershell
  docker compose down
  ```
- **Full reset (WARNING: deletes all database data in `mysql_data`):**
  ```powershell
  docker compose down -v
  ```

---

## 6. Inspecting MySQL Inside Docker

```powershell
docker compose exec mysql mysql -uplaceme -pplaceme placeme
```
