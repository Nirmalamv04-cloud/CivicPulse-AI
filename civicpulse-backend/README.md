# CivicPulse AI - Backend

Spring Boot 4.1 / Java 25 / MySQL 8 modular monolith for AI-assisted civic complaint management.

## 1. Quick start

```bash
cp .env.example .env            # then edit it (see below)
openssl rand -base64 48         # paste the output as JWT_SECRET in .env
docker compose up -d            # MySQL 8.4 on localhost:3306 (database "civicpulse")
mvn spring-boot:run             # Flyway creates the schema + default departments on first start
```

Required in `.env`: `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` (docker only), `JWT_SECRET` (Base64, >= 44 chars).
To get your first administrator, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` (12-72 chars) once;
the account is created at startup only if no ADMIN exists yet. Remove the password from `.env` afterwards.

Without Docker, create the DB manually:
```sql
CREATE DATABASE civicpulse CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'civicpulse'@'localhost' IDENTIFIED BY 'your-password';
GRANT ALL PRIVILEGES ON civicpulse.* TO 'civicpulse'@'localhost';
```

* Swagger UI: http://localhost:8080/swagger-ui.html (click **Authorize**, paste the JWT from `/api/v1/auth/login`)
* Health: http://localhost:8080/actuator/health
* Production: `SPRING_PROFILES_ACTIVE=prod`, set `DB_URL`, `SWAGGER_ENABLED=true` only if you want Swagger.

## 2. Environment variables

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC URL (required in prod) | local MySQL (dev profile) |
| `DB_USERNAME` / `DB_PASSWORD` | DB credentials | `civicpulse` / **required** |
| `JPA_DDL_AUTO` | `none` or `validate` (verifies entity mappings against the Flyway schema) | `none` |
| `JWT_SECRET` | Base64 HMAC key, >= 44 chars | **required** |
| `JWT_ACCESS_TOKEN_TTL` | ISO-8601 duration | `PT30M` |
| `BOOTSTRAP_ADMIN_EMAIL/PASSWORD/NAME` | first admin | empty (disabled) |
| `CORS_ALLOWED_ORIGINS` | comma separated | `http://localhost:5173,http://localhost:3000` |
| `STORAGE_LOCAL_ROOT` | upload directory | `./uploads` |
| `AI_ENABLED` / `AI_BASE_URL` | Python AI service | `true` / `http://localhost:8000` |

Tuning knobs live under `civicpulse.*` in `application.yml` (AI thresholds, reopen window, max reopens, upload limits, hotspot cell size).

## 3. Roles and security

* `CITIZEN` (self-registration), `ADMIN`, `DEPARTMENT_OFFICER` (one department). Only an ADMIN can create admins/officers or change roles.
* Stateless JWT (HS256), BCrypt passwords, user reloaded from DB on every request (disable/role change is immediate).
* Ownership enforced in services (`ComplaintAccessPolicy`): citizens see only their own complaints; officers only complaints assigned to their department; admins everything. Same rules apply to attachments, evidence, history, analytics and map data.
* Uploads: size limit, type whitelist (JPEG/PNG/WebP), magic-byte sniffing, random server-side names, path-traversal-safe storage, downloads only through authorised endpoints.

## 4. API summary (base `/api/v1`)

All errors share one shape: `{timestamp,status,error,code,message,path,fieldErrors[]}`. Lists return `{content,page,size,totalElements,totalPages,first,last}` and accept `page`, `size` (max 100), `sortBy`, `direction`.

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/register`, `POST /auth/login` |
| Users | `GET/PUT /users/me`, `PUT /users/me/password`, ADMIN: `POST /users`, `GET /users`, `GET /users/{id}`, `PATCH /users/{id}/role`, `PATCH /users/{id}/status` |
| Complaints | `POST /complaints` (multipart: JSON part `data` + `images`), `GET /complaints/me`, `GET /complaints` (ADMIN/OFFICER; filters `status,category,priority,departmentId,officerId,keyword,createdFrom,createdTo,minLat..maxLng`), `GET/PUT /complaints/{id}`, `POST /complaints/{id}/withdraw`, `PATCH /complaints/{id}/classification` (ADMIN), `GET /complaints/{id}/history`, `POST/GET /complaints/{id}/attachments`, `GET /complaints/{id}/attachments/{aid}/file` |
| Lifecycle | `POST /complaints/{id}/status` `{newStatus, remarks}` |
| Departments | `POST/PUT/GET /departments`, `GET /departments/{id}`, `POST/GET /departments/{id}/officers`, `GET /departments/{id}/complaints`, `GET /departments/{id}/workload` |
| Assignment | `POST /complaints/{id}/assignments`, `POST .../assignments/reassign`, `GET .../assignments` |
| AI (ADMIN) | `GET /complaints/{id}/ai-prediction`, `POST .../ai-prediction/reanalyze`, `PUT .../ai-prediction/review`, `GET /complaints/{id}/duplicates`, `PUT .../duplicates/{linkId}/review` |
| Location | `GET /locations/complaints` (bounding box markers), `GET /locations/hotspots?cellSize=` |
| Verification | `POST/GET /complaints/{id}/evidence`, `GET .../evidence/{eid}/file`, `PUT .../evidence/{eid}/review` (ADMIN), `POST/GET .../feedback`, `POST .../reopen` |
| Analytics | `GET /analytics/summary`, `/by-category`, `/by-department`, `/by-priority`, `/resolution-time`, `/trends?granularity=DAY|WEEK|MONTH`, `/geo-distribution` (optional `from`,`to` as `yyyy-MM-dd`) |

### Status lifecycle
`SUBMITTED -> UNDER_REVIEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED`, plus `REJECTED` (also used for citizen withdrawal while SUBMITTED/UNDER_REVIEW) and `REOPENED` (from RESOLVED/CLOSED within the window, or REJECTED by admin).
Every change is stored with previous status, new status, user, timestamp and remarks. Assignment to `ASSIGNED` happens only through the assignment endpoints. Officers must upload evidence before `RESOLVED`; a satisfied citizen's feedback closes the complaint.

## 5. AI service contract (Python FastAPI)

The backend calls the service in the background after a complaint is committed. If it is disabled, slow (timeouts: 2s connect, 10s read) or down, a `FALLBACK` prediction is stored and the complaint goes to manual review; nothing is invented.

`POST {AI_BASE_URL}/api/v1/classify`
```json
{"complaint_id": 12, "title": "...", "description": "...", "latitude": 12.29, "longitude": 76.63}
```
->
```json
{"category":"ROAD_DAMAGE","priority":"HIGH","department_code":"ROADS","confidence":0.93,"model_version":"v1.2"}
```
Categories: `ROAD_DAMAGE, GARBAGE, WATER_SUPPLY, DRAINAGE, STREETLIGHT, SANITATION, OTHER`. Priorities: `LOW, MEDIUM, HIGH, CRITICAL`. Department codes: `ROADS, WASTE, WATER, DRAINAGE, STREETLIGHT, SANITATION, GENERAL` (seeded by migration V2).

`POST {AI_BASE_URL}/api/v1/duplicates`
```json
{"complaint": {"id":12,"title":"..","description":"..","latitude":12.29,"longitude":76.63,"created_at":"2026-11-21T10:00:00Z"},
 "candidates": [ {same shape} ]}
```
->
```json
{"matches":[{"complaint_id":7,"similarity":0.91}]}
```
Predictions with confidence >= 0.60 are applied immediately (category only if it was still OTHER); admins can accept, correct or reject via `/ai-prediction/review`. Matches >= 0.80 become reviewable duplicate suggestions.

## 6. Tests

```bash
mvn test                                  # unit tests, no database needed
docker compose up -d && CIVICPULSE_IT=true mvn test -Dtest=ApiIntegrationTest   # end-to-end against real MySQL
```

## 7. Known limitations / future work
* Login rate-limiting / account lockout, refresh tokens and password reset are not implemented.
* Uploaded files written before a failed DB commit are not garbage-collected; S3 storage is a future `FileStorageService` implementation.
* Notifications (e-mail/SMS) are not implemented; `ComplaintCreatedEvent` is the extension point.
* Hotspots use grid aggregation (no MySQL spatial types / radius queries yet).
