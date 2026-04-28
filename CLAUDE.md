# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

LabEdit is a lab data recording platform with three modules:
- **backend** — Spring Boot 3.2 / Java 17 REST API (Gradle)
- **admin** — Vue 3 + Element Plus management dashboard (Vite)
- **c-app** — uni-app (Vue 3) H5/WeChat mini-program for end users (Vite)

Infrastructure: MySQL 8.0, MinIO object storage, all orchestrated via Docker Compose.

## Development Commands

### Backend (Spring Boot / Gradle)
```bash
cd backend
./gradlew bootRun                          # Start dev server (port 8080, uses .env)
./gradlew test                             # Run all tests
./gradlew test --tests "com.labedit.xxx"   # Run a single test class
./gradlew build                            # Build (no Docker)
```

### Admin (Vue 3 + Element Plus)
```bash
cd admin
npm run dev        # Vite dev server with HMR
npm run build      # Production build to dist/
npm run preview    # Preview production build locally
```

### C-App (uni-app)
```bash
cd c-app
npm run dev:h5            # H5 dev server
npm run dev:mp-weixin     # WeChat mini-program dev
npm run build:h5          # H5 production build
npm run build:mp-weixin   # WeChat mini-program build
```

### Docker (full stack)
```bash
cp .env.example .env    # First time: create env file and fill in secrets
docker compose up -d    # Start all services (MySQL, MinIO, backend, admin, c-app)
docker compose down     # Stop all services
```

## Architecture

### Backend Package Layout (`com.labedit`)

| Package | Role |
|---------|------|
| `entity/` | JPA entities: `User`, `Project`, `Tag`, `Record`, `RecordValue`, `Image`, `AdminUser`, `SystemConfig` |
| `repository/` | Spring Data JPA repositories (one per entity) |
| `service/` | Business logic: `ProjectService`, `RecordService`, `ImageService`, `UserService`, `AdminService`, `AIService`, `SmsService`, `StatsService`, `SystemConfigService` |
| `controller/` | Public REST controllers mapped to `/api/...` |
| `controller/admin/` | Admin REST controllers mapped to `/api/admin/...` |
| `config/` | `JwtUtil`, `AdminAuthInterceptor`, `AdminWebConfig` (interceptor registration), `WebMvcConfig` (CORS), `MinIOConfig` |
| `dto/` | Request/response DTOs |
| `common/` | `Result<T>` (standard `{code, message, data}` response envelope), `BusinessException`, `GlobalExceptionHandler` |

### Authentication

Two separate JWT token types:
- **Admin tokens** (`type` not set): short-lived (default 24h), issued at `POST /api/admin/login`. The `AdminAuthInterceptor` guards all `/api/admin/**` except `/api/admin/login`.
- **User tokens** (`type: "user"`): long-lived (default 3 days), include `sessionVersion` for invalidation. Issued at `/api/auth/login` (WeChat code), `/api/auth/phone-login`, `/api/auth/auto-login`.

User C-app API endpoints require explicit `userId` parameters — there is no user-facing auth interceptor.

### Dynamic System Configuration

The `system_config` table stores runtime-swappable configurations (MinIO credentials, Aliyun SMS settings, AI model API keys). Type enum: `MINIO`, `ALIYUN_SMS`, `AI_MODEL`. Managed via the admin SystemConfig CRUD UI and API. `AIService` reads the active `AI_MODEL` config at call time, allowing hot model/key swapping.

### Data Model Hierarchy

```
User (WeChat users)
  └─ Project (named groups of measurement tags)
       ├─ Tag (label definitions within a project)
       └─ Record (timestamped data entry)
            └─ RecordValue (tag value for a record: record_id + tag_id + value)
  └─ Image (uploaded to MinIO, optionally linked to a Record, AI-analyzed)
```

`AdminUser` is a separate table for admin panel authentication.

### Frontend Request Flow

Both admin and c-app run behind nginx (in Docker). Nginx serves the SPA and proxies `/api/` requests to `labedit-backend:8080`. Admin uses `axios` with JWT Bearer token in `Authorization` header. C-app uses uni-app's `uni.request` and `uni.uploadFile` APIs with the same token pattern.

### AI Image Analysis

`AIService` calls an OpenAI-compatible chat completions API. If the configured model supports vision (`vision: true`), it sends base64-encoded images. Otherwise it falls back to text-only prompts. When no AI config is active, it returns simulated data so the app remains functional.

## Key Conventions

- API response format: `Result<T>` with `code` (200 = success), `message`, `data`. Frontend interceptors check `code !== 200`.
- Backend uses constructor injection (no `@Autowired`). JPA `ddl-auto: update` in dev — schema.sql is for clean Docker init only.
- H5 uses hash routing; admin uses HTML5 history mode. Both nginx configs fall back to `/index.html` for SPA routing.
- `.env` is gitignored, `.env.example` is the template. Environment variables are consumed by Docker Compose and Spring Boot.
