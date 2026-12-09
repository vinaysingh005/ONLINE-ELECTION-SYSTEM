# Local Setup & Deployment Guide

## 1. Prerequisites

- **Java 21 (JDK 21)**
- **Maven 3.9+** (or Maven Wrapper `./mvnw`)
- **Node.js 20+** and **npm 10+**
- **MySQL 8.0+** (or use the `dev` profile for embedded H2 MySQL-mode during quick evaluation)

---

## 2. Environment Variables

Copy `.env.example` to `.env` in the repository root and configure your values:

```bash
cp .env.example .env
```

Key variables:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (at least 64 random characters)
- `DEMO_SEED_ENABLED=true` (seeds demo admin, voters, elections, and candidates on first boot)
- `DEMO_ADMIN_EMAIL`, `DEMO_ADMIN_PASSWORD`, `DEMO_VOTER_PASSWORD`

---

## 3. MySQL 8 Setup

1. Start MySQL 8 Server.
2. Create the database and dedicated user:

```sql
CREATE DATABASE IF NOT EXISTS online_election_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'election_user'@'localhost' IDENTIFIED BY 'change_me_strong_db_password';
GRANT ALL PRIVILEGES ON online_election_db.* TO 'election_user'@'localhost';
FLUSH PRIVILEGES;
```

3. Optionally run `database/schema.sql` and `database/sample-data.sql` directly:

```bash
mysql -u election_user -p < database/schema.sql
mysql -u election_user -p < database/sample-data.sql
```

*(Spring Boot JPA `ddl-auto: update` and `DataInitializer` also automatically initialize tables and demo records when `DEMO_SEED_ENABLED=true`.)*

---

## 4. Running the Backend (Spring Boot 3)

```bash
cd backend
mvn spring-boot:run
```

Or run with the **Supabase PostgreSQL** profile (`election` schema):

1. Open your Supabase project in the Supabase Dashboard and click **Connect** &rarr; **Session pooler** (port `5432`, IPv4 compatible; do not use transaction pooler port `6543` with Hibernate).
2. Run [database/migrations/001_create_election_schema.sql](../database/migrations/001_create_election_schema.sql) and [database/migrations/002_seed_roles_and_sample_catalog.sql](../database/migrations/002_seed_roles_and_sample_catalog.sql) in the Supabase SQL Editor (if not already applied).
3. Set environment variables (in `.env` or your shell — never commit credentials):

```powershell
$env:SPRING_PROFILES_ACTIVE="supabase"
$env:SUPABASE_DB_HOST="<your-session-pooler-host>"
$env:SUPABASE_DB_USERNAME="postgres.<your-project-ref>"
$env:SUPABASE_DB_PASSWORD="<your-supabase-db-password>"
```

3. Start the backend (`election.*` tables are already migrated in Supabase):

```bash
cd backend
mvn spring-boot:run
```

Or run with the embedded H2 MySQL-compatibility profile (no external database required for evaluation):

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Run automated JUnit 5 + Mockito + MockMvc tests:

```bash
cd backend
mvn test
```

Backend API runs at `http://localhost:8080`.

---

## 5. Running the Frontend (React + Vite)

```bash
cd frontend
npm install
npm run dev
```

Frontend runs at `http://localhost:5173` and proxies `/api` and `/uploads` to `http://localhost:8080`.

For a production build:

```bash
cd frontend
npm run build
```
