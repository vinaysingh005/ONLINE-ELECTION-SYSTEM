# CivicVote — Advanced Online Election System

A complete, full-stack **Online Election System** built with **Java 21**, **Spring Boot 3**, **Spring Security + JWT**, **Supabase PostgreSQL / MySQL 8**, and **React (Vite + Tailwind CSS + Recharts)**.

> **Academic Demonstration Notice:** This project implements a clearly documented simulated election workflow for educational and institutional demonstration purposes. It does **not** claim legal certification, cryptographic end-to-end verifiability, or tamper-proof public election security. See [Database Design & Security Limitations](docs/DATABASE_DESIGN.md) for details.

---

## 1. Key Modules

- **Public Landing Page**: System overview, live active/upcoming election feed, security architecture highlights, and registration/login portals.
- **Authentication & RBAC**: Voter registration (18+ validation, auto-generated `VTR-YYYY-XXXXXX` IDs), BCrypt password hashing, stateless JWT Bearer authentication, server-side logout token revocation, password reset flow, and sliding-window rate limiting.
- **Admin Governance Dashboard**: KPI metrics, interactive Recharts analytics, recent audit activities.
- **Election Lifecycle Management**: Create, edit, delete (`DRAFT` only), assign/remove candidates with ballot numbers, publish elections, manage time windows, and publish official results.
- **Candidate Management**: Create/edit candidate profiles, upload profile photos, manage manifestos and status.
- **Voter Verification Registry**: Search/filter voters, approve/reject eligibility, activate/suspend accounts.
- **Voting Booth Workflow**: Eligibility & time-window checks, candidate profile inspection, confirmation dialog, single-vote lock, decoupled ballot persistence, and participation receipt codes.
- **Results, Analytics & Reports**: Candidate-wise vote counts, percentages, winner/tie detection, timeline charts, CSV downloads, and print-to-PDF formatted reports.

---

## 2. System Architecture

```mermaid
flowchart LR
    UI["React + Vite + Tailwind + Recharts"] -->|REST JSON + JWT| Filter["RateLimit & JWT Auth Filters"]
    Filter --> Ctrl["Spring Boot 3 REST Controllers"]
    Ctrl --> Svc["Transactional Services & RBAC"]
    Svc --> Repo["Spring Data JPA / Hibernate"]
    Repo --> DB[("Supabase PostgreSQL / MySQL 8")]
    Svc --> Uploads["Local /uploads Storage"]
```

---

## 3. Voting Workflow Flowchart

```mermaid
flowchart TD
    A["Voter Registers"] --> B["Admin Verifies Eligibility"]
    B --> C{"Account ACTIVE & VERIFIED?"}
    C -- No --> D["Voting Blocked (403)"]
    C -- Yes --> E{"Within Election Time Window?"}
    E -- No --> F["Window Error (400)"]
    E -- Yes --> G{"Already Voted?"}
    G -- Yes --> H["Duplicate Blocked (409)"]
    G -- No --> I["Confirm Selection"]
    I --> J["@Transactional: Mark voter_election_status + Insert Decoupled votes Row"]
    J --> K["Return Receipt Code"]
```

---

## 4. Project Structure

```text
online-election-system/
├── backend/                                        # Java 21 + Spring Boot 3 REST API
│   └── src/main/resources/
│       ├── application.yml                         # Default MySQL 8 & security configuration
│       ├── application-supabase.yml                # Supabase PostgreSQL (`election` schema) profile
│       └── application-dev.yml                     # Embedded H2 (MySQL mode) local evaluation profile
├── frontend/                                       # React + Vite + Tailwind CSS + Recharts
├── database/
│   ├── migrations/
│   │   ├── 001_create_election_schema.sql          # Supabase Postgres schema, tables, indexes, constraints & RLS
│   │   └── 002_seed_roles_and_sample_catalog.sql   # Idempotent Postgres roles & sample candidates seed
│   ├── supabase-postgres-schema.sql                # Consolidated Supabase PostgreSQL DDL
│   ├── schema.sql                                  # Normalized MySQL 8 schema DDL
│   └── sample-data.sql                             # MySQL 8 idempotent roles & sample candidates seed
├── docs/                                           # API docs, DB design, Setup guide, Postman collection
├── .env.example                                    # Environment variable template (no real secrets)
└── README.md
```

---

## 5. Complete Database Setup Instructions

All database credentials and JWT secrets are loaded from environment variables (never commit `.env` or real credentials to GitHub). Start by copying the template:

```bash
cp .env.example .env
```

### Database Schema Inventory (12 Tables)

| Table | Purpose | Key Indexes & Constraints |
| --- | --- | --- |
| `roles` | Authorization roles (`ROLE_ADMIN`, `ROLE_VOTER`) | `UNIQUE(name)` |
| `users` | Login accounts & account status (`PENDING`, `ACTIVE`, `SUSPENDED`, `REJECTED`) | `UNIQUE(email)`, `idx_users_status` |
| `user_roles` | Many-to-many user-role mapping | Composite PK `(user_id, role_id)`, `idx_user_roles_role_id` |
| `voters` | Voter profile, generated `voter_id_number`, and eligibility verification state | `UNIQUE(user_id)`, `UNIQUE(voter_id_number)`, `idx_voters_eligibility`, `idx_voters_verified_by` |
| `elections` | Election schedule, lifecycle status, and result publication flag | `CHECK(end_date > start_date)`, `idx_elections_status`, `idx_elections_window`, `idx_elections_created_by` |
| `candidates` | Candidate profiles, party/group, biography, and manifesto | `idx_candidates_status` |
| `election_candidates` | Ballot assignments & ballot numbers per election | `UNIQUE(election_id, candidate_id)`, `UNIQUE(election_id, ballot_number)`, `idx_ec_election_status`, `idx_ec_candidate_id` |
| `voter_election_status` | Voter participation ledger (`has_voted`, `voted_at`, `receipt_code`) — no candidate choice | `UNIQUE(voter_id, election_id)`, `UNIQUE(receipt_code)`, `idx_ves_election_voted` |
| `votes` | Decoupled ballot box (`election_id`, `candidate_id`, `ballot_token_hash`) — omits `voter_id`/`user_id` | `UNIQUE(ballot_token_hash)`, `idx_votes_election_candidate`, `idx_votes_candidate_id`, `idx_votes_cast_at` |
| `audit_logs` | Immutable security & governance activity log | `idx_audit_action`, `idx_audit_created_at`, `idx_audit_actor_user_id` |
| `notifications` | User-facing eligibility and voting notifications | `idx_notifications_user_read` |
| `password_reset_tokens` | SHA-256 hashed password reset tokens with expiration | `UNIQUE(token_hash)`, `idx_prt_expires`, `idx_prt_user_id` |

See [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) for the full Entity Relationship Diagram (ERD) and ballot-separation security notes.

---

### Option A: Supabase PostgreSQL (Cloud Hosted, `supabase` Profile)

This project supports hosting all tables inside an isolated private PostgreSQL schema (`election`) with Row Level Security (RLS) enabled on every table.

1. **Apply Migrations in Supabase SQL Editor** (or via Supabase CLI/MCP):
   - Run [database/migrations/001_create_election_schema.sql](database/migrations/001_create_election_schema.sql)
   - Run [database/migrations/002_seed_roles_and_sample_catalog.sql](database/migrations/002_seed_roles_and_sample_catalog.sql)
2. **Get Connection Details**:
   - In the Supabase Dashboard, click **Connect** &rarr; **Session pooler** (port `5432`, IPv4-compatible).
   - *Important:* Do **not** use Transaction Pooler (port `6543`) because Hibernate/JPA uses server-side prepared statements.
3. **Configure Environment Variables** (in `.env` or your shell — never commit credentials):
   ```powershell
   $env:SPRING_PROFILES_ACTIVE="supabase"
   $env:SUPABASE_DB_HOST="<your-region>.pooler.supabase.com"
   $env:SUPABASE_DB_PORT="5432"
   $env:SUPABASE_DB_NAME="postgres"
   $env:SUPABASE_DB_USERNAME="postgres.<your-project-ref>"
   $env:SUPABASE_DB_PASSWORD="<your-supabase-db-password>"
   $env:JWT_SECRET="<at-least-64-char-random-secret>"
   ```
4. **Start the Backend**:
   ```bash
   cd backend
   mvn spring-boot:run
   ```

---

### Option B: MySQL 8 (Default `mysql` Profile)

1. **Create Database & Apply Schema + Seed Scripts**:
   ```bash
   mysql -u root -p < database/schema.sql
   mysql -u root -p < database/sample-data.sql
   ```
2. **Create Dedicated DB User & Set Environment Variables**:
   ```sql
   CREATE USER IF NOT EXISTS 'election_user'@'localhost' IDENTIFIED BY '<strong-password>';
   GRANT ALL PRIVILEGES ON online_election_db.* TO 'election_user'@'localhost';
   FLUSH PRIVILEGES;
   ```
   ```powershell
   $env:SPRING_PROFILES_ACTIVE="mysql"
   $env:DB_HOST="localhost"
   $env:DB_PORT="3306"
   $env:DB_NAME="online_election_db"
   $env:DB_USERNAME="election_user"
   $env:DB_PASSWORD="<strong-password>"
   $env:JWT_SECRET="<at-least-64-char-random-secret>"
   ```
3. **Start the Backend**:
   ```bash
   cd backend
   mvn spring-boot:run
   ```

---

### Option C: Local Embedded H2 Evaluation (`dev` Profile)

Run without any external database server (uses H2 in MySQL compatibility mode):

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

---

### Running the Frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

---

## 6. Local Demo Accounts & Seeding

When `DEMO_SEED_ENABLED=true` on first startup with an empty `users` table, `DataInitializer` automatically seeds sample elections, candidates, ballots, and demo accounts using BCrypt hashes generated from your `DEMO_ADMIN_PASSWORD` and `DEMO_VOTER_PASSWORD` environment variables (never hardcoded in SQL):

| Role | Email | Env Variable Controlling Password | Notes |
| --- | --- | --- | --- |
| **Admin** | `admin@election.local` | `DEMO_ADMIN_PASSWORD` | Full governance & publishing access |
| **Verified Voter** | `alice.voter@election.local` | `DEMO_VOTER_PASSWORD` | Verified; has not yet voted in the active election |
| **Pending Voter** | `sofia.pending@election.local` | `DEMO_VOTER_PASSWORD` | Pending verification in Admin Voter Registry |

---

## 7. Testing & Documentation

- **Backend Unit & Integration Tests (JUnit 5 + Mockito + MockMvc)**:
  ```bash
  cd backend
  mvn test
  ```
- **API Testing**: Import [docs/POSTMAN_COLLECTION.json](docs/POSTMAN_COLLECTION.json) into Postman.
- **Detailed Documentation**:
  - [API Documentation](docs/API_DOCUMENTATION.md)
  - [Database Design & ERD](docs/DATABASE_DESIGN.md)
  - [Setup Guide](docs/SETUP_GUIDE.md)
