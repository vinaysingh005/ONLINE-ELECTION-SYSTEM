# CivicVote — Advanced Online Election System

A complete, full-stack **Online Election System** built with **Java 21**, **Spring Boot 3**, **Spring Security + JWT**, **MySQL 8**, and **React (Vite + Tailwind CSS + Recharts)**.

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
    Repo --> DB[("MySQL 8 Database")]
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
├── backend/                  # Java 21 + Spring Boot 3 REST API
├── frontend/                 # React + Vite + Tailwind CSS + Recharts
├── database/                 # MySQL 8 schema.sql & sample-data.sql
├── docs/                     # API docs, DB design, Setup guide, Postman collection
├── .env.example              # Environment configuration template
└── README.md
```

---

## 5. Quick Start

See [docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md) for complete instructions.

1. Copy `.env.example` to `.env` and configure MySQL credentials & `JWT_SECRET`.
2. Initialize MySQL (`database/schema.sql`) or run backend with `-Dspring-boot.run.profiles=dev` for embedded H2 MySQL-mode testing.
3. Start backend: `cd backend && mvn spring-boot:run`
4. Start frontend: `cd frontend && npm install && npm run dev`
5. Open `http://localhost:5173`.

---

## 6. Local Demo Accounts (Change Before Any Deployment)

When `DEMO_SEED_ENABLED=true` on first startup, `DataInitializer` seeds local demonstration accounts using the values configured in your environment (`DEMO_ADMIN_PASSWORD` / `DEMO_VOTER_PASSWORD`):

| Role | Email | Default Local Env Password | Notes |
| --- | --- | --- | --- |
| **Admin** | `admin@election.local` | `DemoAdmin!2026` | Full governance & publishing access |
| **Verified Voter** | `alice.voter@election.local` | `DemoVoter!2026` | Verified; has not yet voted in the active 2026 Student Council election |
| **Pending Voter** | `sofia.pending@election.local` | `DemoVoter!2026` | Pending verification in Admin Voter Registry |

---

## 7. Testing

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
