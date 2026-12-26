# Deployment Guide — Health Data Management and Informatics System

Java 21 · Spring Boot 3.3.5 · MySQL 8.0 · Google Gemini AI Report Explainer

## 1. Configuration (environment variables only — no secrets in files)

| Variable | Default | Purpose |
|---|---|---|
| `MYSQL_URL` | `jdbc:mysql://localhost:3306/health_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8` | MySQL JDBC URL |
| `MYSQL_USERNAME` | `root` | MySQL user |
| `MYSQL_PASSWORD` | *(empty)* | MySQL password (required for MySQL 8 root) |
| `GEMINI_API_KEY` | *(empty)* | Required for live AI PDF explanations |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Gemini model ID |
| `SERVER_PORT` | `8080` | HTTP port (`--server.port=...` also works) |

Active Spring profile is `mysql` in `src/main/resources/application.properties`.

### MySQL schema
`spring.jpa.hibernate.ddl-auto=update` creates/updates tables automatically. For a fresh manual setup, run `database/schema.sql` (and optionally `database/sample_data.sql`).

## 1b. Run directly in IntelliJ IDEA (MySQL already wired)

Open `C:\Users\amita\f1\Health_Data_Management_System` in IntelliJ IDEA. The bundled run configuration **HealthcareApplication** already sets:
- Active profile: `mysql`
- `MYSQL_USERNAME = root`
- `MYSQL_PASSWORD = password` (edit in *Run → Edit Configurations → Environment variables* if your root password changes)

Click **Run ▶** on `HealthcareApplication` and open `http://localhost:8080`.

To add the **GEMINI_API_KEY** for live AI explanations: *Run → Edit Configurations → Environment variables → +* → `GEMINI_API_KEY = <your-key>`.

To browse the database inside IntelliJ: **View → Tool Windows → Database → + → Data Source → MySQL**, set Host `localhost`, Port `3306`, Database `health_db`, User `root`, Password `password`, then **Test Connection**.

> Note: stop any other instance on port 8080 (e.g. the running JAR) before starting from IntelliJ.

## 2. Run locally with the executable JAR

```powershell
cd C:\Users\amita\f1\Health_Data_Management_System
.\mvnw.cmd package -DskipTests
.\start-mysql.cmd "your-mysql-password" "your-gemini-api-key"
```

Or directly:

```powershell
$env:MYSQL_USERNAME = "root"
$env:MYSQL_PASSWORD = "your-mysql-password"
$env:GEMINI_API_KEY = "your-gemini-api-key"
java -jar target\health-data-system-1.0.0.jar
```

Open `http://localhost:8080`.
Default logins: `admin / admin123` (ADMIN), `staff / staff123` (STAFF). Only ADMIN and STAFF can use `/api/ai`.

## 3. Single-container deployment (using your existing MySQL on the host)
```powershell
docker build -t health-data-system .
docker run -d --name health-data-system -p 8080:8080 `
  -e MYSQL_URL="jdbc:mysql://host.docker.internal:3306/health_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8" `
  -e MYSQL_USERNAME=root `
  -e MYSQL_PASSWORD="your-mysql-password" `
  -e GEMINI_API_KEY="your-gemini-api-key" `
  health-data-system
```

## 3b. Deploy to Railway (exact steps)

1. Go to [railway.app](https://railway.app) → **New Project → Deploy from GitHub repo** → select `amitkratos101/health-data-system`.
   Railway detects the `Dockerfile` and builds automatically.
2. In the same Railway project click **+ New → Database → MySQL** and wait until it is running.
3. Click the **app service → Variables → + New Variable → Raw Editor** and add:
   ```
   SPRING_PROFILES_ACTIVE=mysql
   MYSQL_URL=jdbc:mysql://${{MySQL.MYSQL_HOST}}:${{MySQL.MYSQL_PORT}}/${{MySQL.MYSQL_DATABASE}}?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
   MYSQL_USERNAME=${{MySQL.MYSQL_USER}}
   MYSQL_PASSWORD=${{MySQL.MYSQL_PASSWORD}}
   GEMINI_API_KEY=<your-gemini-api-key>
   GEMINI_MODEL=gemini-3.5-flash-lite
   ```
   *(Railway's built-in `MYSQL_URL` is `mysql://...`, so the `jdbc:mysql://...` value above is required.)*
4. In **Settings → Healthcheck**, set **HTTP Path** to `/` (returns 200). Optionally set **Healthcheck Timeout** to 60s for the first Java startup.
5. Railway redeploys automatically. Open the generated `*.up.railway.app` URL and log in with `admin / admin123`.

Note: `server.port=${PORT:8080}` makes Spring Boot listen on Railway's assigned `PORT`. Tables and default users are created automatically on first start (`ddl-auto=update` + `DataInitializer`).

## 3c. Deploy to another cloud host (VPS / Render / Fly.io)
1. Push the project folder to a Git repository (do **not** commit `.env`, passwords, or API keys).
2. Provision a **managed MySQL 8.0** database on the same host/provider.
3. Use the `Dockerfile` build and set these environment variables on the host:
   `MYSQL_URL`, `MYSQL_USERNAME`, `MYSQL_PASSWORD`, `GEMINI_API_KEY`, `GEMINI_MODEL`.
4. Run `database/schema.sql` once if you want a clean schema with indexes; otherwise Hibernate `ddl-auto=update` creates the tables automatically.
5. Open the assigned HTTP URL and log in with `admin / admin123`.

## 4. Verify deployment

```powershell
# Login (saves session cookie)
curl -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}'

curl -b cookies.txt http://localhost:8080/api/patients
curl -b cookies.txt http://localhost:8080/api/appointments
curl -b cookies.txt http://localhost:8080/api/records
curl -b cookies.txt http://localhost:8080/api/dashboard/stats
curl -b cookies.txt http://localhost:8080/api/ai/status
curl -b cookies.txt http://localhost:8080/api/ai/reports

# AI PDF explanation (ADMIN / STAFF only)
curl -b cookies.txt -X POST http://localhost:8080/api/ai/explain-report `
  -F "file=@sample_lab_report.pdf;type=application/pdf" `
  -F "patientId=1" -F "includeHinglish=false"
```

## 4b. Role-Based Accounts (ADMIN / STAFF / PATIENT)

Default seeded accounts:
- **Admin:** `admin / admin123` → `/index.html`
- **Staff:** `staff / staff123` → `/index.html`
- **Demo Patient:** `patient1 / patient123` (linked to Aarav Sharma) → `/patient-dashboard.html`

Patient self-registration: `/register.html` → `POST /api/auth/register/patient`.
If a patient with the same phone already exists in `patients` and has no linked account, the new account is linked to that existing patient record (no duplicate patient rows).

## 5. Notes
- Never commit `MYSQL_PASSWORD` or `GEMINI_API_KEY` to source control.
- H2 profile remains intact for zero-setup evaluation: `--spring.profiles.active=h2`.
- AI explanations are stored in `ai_report_explanations`; raw PDF bytes and extracted report text are never persisted.
