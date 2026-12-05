# Job Board

Applicants browse and apply to jobs; companies manage profiles, listings and application status.

## Contributors

| Area | Developer |
| --- | --- |
| Frontend (`frontend/`) — React and TypeScript | [Moayad Bahashwan — مؤيد باحشوان (@moayadbah)](https://github.com/moayadbah) |
| Backend (`backend/`) — Java and Spring Boot | [Marwan Bahashwan — مروان باحشوان (@mrwanBah)](https://github.com/mrwanBah) |

The frontend was developed by Moayad Bahashwan. Marwan Bahashwan is responsible for the backend.

## Architecture

![Architecture diagram](docs/architecture.png)

Java 17 / Spring Boot, PostgreSQL 16, React 19 / TypeScript, Vite and nginx. Flyway runs database migrations at startup; Hibernate validates the resulting schema.

## Quick start

Requirements: Docker Desktop with its Linux engine running. Generate a JWT key after copying the example configuration. The backend rejects example signing keys. Set a unique database password before deployment. Keep real .env files private.

Windows PowerShell:

```powershell
Copy-Item .env.example .env
$keyBytes = New-Object byte[] 48
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $random.GetBytes($keyBytes) } finally { $random.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
(Get-Content .env) -replace '^JWT_SECRET=.*$', "JWT_SECRET=$env:JWT_SECRET" | Set-Content .env
docker compose up --build --wait
```

macOS / Linux:

```sh
cp .env.example .env
export JWT_SECRET="$(openssl rand -base64 48 | tr -d '\n')"
sed -i.bak "s|^JWT_SECRET=.*|JWT_SECRET=$JWT_SECRET|" .env
docker compose up --build --wait
```

Open http://localhost:5173. API: http://localhost:8080. Swagger: http://localhost:8080/swagger-ui.html. Health: http://localhost:8080/actuator/health.

Demo accounts are disabled in the Compose example. For a disposable development database, explicitly set APP_DEMO_ENABLED=true to create the following accounts:

| Role | Email | Password |
| --- | --- | --- |
| Company | company@example.com | DemoPass123! |
| Applicant | applicant@example.com | DemoPass123! |

For a database-free development session, install JDK 17+ and Node 24. Set JAVA_HOME to your JDK and run:

```powershell
cd backend
.\run-local.ps1
# In another terminal, from the repository root:
cd frontend
npm ci
npm run dev
```

On macOS/Linux use backend/run-local.sh with OpenSSL installed. Both local launchers generate a random signing key when JWT_SECRET is unset. This development profile uses in-memory H2 with the same Flyway migration and resets when stopped. It creates the demo accounts.

## Configuration

| Variable | Purpose / default |
| --- | --- |
| POSTGRES_DB / POSTGRES_USER / POSTGRES_PASSWORD | Compose database settings; example values in .env.example |
| POSTGRES_PORT | Host database port, 5433 |
| SPRING_DATASOURCE_URL / USERNAME / PASSWORD | Backend connection when running outside Compose |
| JWT_SECRET | Required UTF-8 HS256 key, at least 32 bytes; no production default |
| JWT_EXPIRATION | Token lifetime in milliseconds, 86400000 |
| APP_CORS_ALLOWED_ORIGINS | Comma-separated frontend origins, http://localhost:5173 |
| APP_DEMO_ENABLED | Creates demo data only when true; false by default |
| BACKEND_PORT | Host API port, 8080 |
| VITE_API_URL | API server origin; trailing slash accepted; set at frontend build time |
| JAVA_OPTS | JVM options for the backend container |

## API overview

| Endpoint | Access |
| --- | --- |
| POST /api/auth/register, /api/auth/login | Public; registration permits APPLICANT or COMPANY |
| GET /api/auth/me | Bearer token |
| GET /api/jobs | Public search, jobType, companyId, page >= 0, size 1–50; active, unexpired listings |
| GET /api/jobs/{id} | Public details including expiry and company |
| POST /api/jobs | Company |
| PUT /api/jobs/{id}, DELETE /api/jobs/{id}, PATCH /api/jobs/{id}/activate | Owning company |
| GET /api/jobs/my | Company's active and inactive listings |
| GET /api/companies/{id} | Public company profile |
| GET, PUT /api/companies/me | Company profile management |
| POST /api/jobs/{id}/apply, GET /api/jobs/{id}/my-application | Applicant |
| GET /api/applications/mine | Applicant status tracking |
| GET /api/jobs/{id}/applications, PUT /api/applications/{id}/status | Owning company |

Login accepts up to 10 attempts per minute per client IP and returns 429 with Retry-After when the limit is reached. Limits count successful and failed attempts and apply equally to existing and unknown accounts. The bounded limiter runs in each backend process and resets on restart. Multi-instance deployments require a shared rate limit at the gateway or a shared store. Behind a reverse proxy, configure trusted client-address forwarding so the limit uses the intended client address. Untrusted X-Forwarded-For values are ignored by default.

Search treats %, _ and ! as literal text. Job creation and editing reject past expiry dates. Pagination rejects offsets above Integer.MAX_VALUE.

Use Swagger's Authorize button with the token returned by login. The Postman collection is in postman/. Errors use {status, message, errors}; validation errors contain field messages. Unauthorized requests return 401, role/ownership failures 403, duplicate data 409.

Run the Postman collection in folder order. Each run creates unique test accounts, records the returned IDs and tokens, then verifies status tracking, deactivation and reactivation. It works independently of the demo seed accounts. Against a running API:

```sh
npx --yes --package=newman@6.2.1 newman run postman/Job-Board-API.postman_collection.json
```

## Verification

```sh
cd backend
./mvnw verify
cd ../frontend
npm ci
npm run build
npm run lint
npm test
```

Windows: replace ./mvnw with .\mvnw.cmd. Backend tests run Flyway on H2 in PostgreSQL mode, independently of Docker. CI runs Maven, frontend lint/tests/build, a full-history gitleaks scan, and a clean Docker/PostgreSQL stack with a Chromium workflow test. To run the browser check against a running stack: cd frontend, npx playwright install chromium, then npm run test:e2e. Also verify the real PostgreSQL/Compose stack and browser workflow before release: register both roles, post a job, apply, change the application status, then confirm the applicant sees it. A successful build alone does not validate that workflow.

## Database upgrades

New databases are initialized by V1__init.sql. Existing installations created by the old schema.sql must be backed up and checked against V1 before performing a deliberate Flyway baseline at version 1. Automatic baselining is disabled. Do not delete a production volume to resolve migration errors.

## Deployment

Frontend on Vercel: root directory frontend, build npm run build, output dist, VITE_API_URL set to the deployed API origin before building. SPA rewrites are in frontend/vercel.json.

Backend on Render/Railway: deploy backend/Dockerfile with managed PostgreSQL; configure the datasource variables, a unique JWT_SECRET and APP_CORS_ALLOWED_ORIGINS set to the exact frontend origin. Use HTTPS and APP_DEMO_ENABLED=false. Expose only the health actuator endpoint; configure the platform health check at /actuator/health. Database migrations run on startup.

## License

No project license was present in the source repository. An MIT grant has not been added because permission from all relevant rights holders has not been established. Contributors are credited above.

## Screenshots

**Home — browse & filter jobs**
![Home page](docs/screenshots/home.png)

**Company profile**
![Company profile](docs/screenshots/company-profile.png)

**Mobile search**
![Mobile search](docs/screenshots/home-mobile.png)

**Post a job**
![Post a job](docs/screenshots/post-job.png)

**Applicant dashboard**
![Applicant dashboard](docs/screenshots/applicant-dashboard.png)

**Company dashboard**
![Company dashboard](docs/screenshots/company-dashboard.png)


## Branching

Work branches start from develop and merge back into develop. Releases merge develop into main without rewriting history.
