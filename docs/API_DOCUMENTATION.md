# REST API Documentation

Base URL (local): `http://localhost:8080/api`

All protected endpoints require header:
`Authorization: Bearer <JWT_ACCESS_TOKEN>`

---

## 1. Authentication (`/api/auth`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new voter account (18+ validation, generates unique `VTR-YYYY-XXXXXX` ID, status `PENDING` eligibility) |
| `POST` | `/api/auth/login` | Public | Authenticate user and return JWT Bearer token + user summary |
| `POST` | `/api/auth/logout` | Authenticated | Revoke active JWT `jti` on the server and record audit log |
| `GET` | `/api/auth/me` | Authenticated | Return current authenticated user & voter profile summary |
| `POST` | `/api/auth/forgot-password` | Public | Generate time-limited password reset token (simulated demo output) |
| `POST` | `/api/auth/reset-password` | Public | Reset password using valid, unexpired token |
| `POST` | `/api/auth/change-password` | Authenticated | Change password while signed in |

---

## 2. Public Overview (`/api/public`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/public/overview` | Public | Aggregate platform stats + non-draft elections for landing page |
| `GET` | `/api/public/elections` | Public | List published elections (`ACTIVE`, `UPCOMING`, `COMPLETED`) |

---

## 3. Admin Governance (`/api/admin`) — Requires `ROLE_ADMIN`

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/admin/dashboard` | KPI counts, election turnout summaries, recent audit activities |
| `GET` | `/api/admin/elections` | List all elections including `DRAFT` and `CANCELLED` |
| `GET` | `/api/admin/voters` | Search & filter voters (`search`, `eligibility`, `accountStatus`, `page`, `size`) |
| `GET` | `/api/admin/voters/{id}` | View single voter details |
| `PATCH` | `/api/admin/voters/{id}/eligibility` | Approve (`VERIFIED`) or reject (`REJECTED`) voter eligibility |
| `PATCH` | `/api/admin/voters/{id}/status` | Activate (`ACTIVE`) or suspend (`SUSPENDED`) voter account |
| `GET` | `/api/admin/audit-logs` | Search & paginate immutable audit logs |
| `GET` | `/api/admin/reports/voters/csv` | Download Voter Registry CSV |
| `GET` | `/api/admin/reports/candidates/csv` | Download Candidate Directory CSV |
| `GET` | `/api/admin/reports/elections/csv` | Download Elections Summary CSV |

---

## 4. Elections (`/api/elections`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/elections` | `ROLE_ADMIN` | Create an election (defaults to `DRAFT`) |
| `GET` | `/api/elections` | Authenticated | List elections (admins see drafts; voters see published) |
| `GET` | `/api/elections/{id}` | Authenticated | Get election details including assigned ballot candidates |
| `PUT` | `/api/elections/{id}` | `ROLE_ADMIN` | Update election details, schedule, or status |
| `DELETE` | `/api/elections/{id}` | `ROLE_ADMIN` | Delete a `DRAFT` election (non-draft deletion rejected with `400`) |
| `POST` | `/api/elections/{id}/publish` | `ROLE_ADMIN` | Publish a `DRAFT` election (requires >= 2 approved candidates) |
| `PATCH` | `/api/elections/{id}/status` | `ROLE_ADMIN` | Explicitly update election lifecycle status |
| `POST` | `/api/elections/{id}/publish-results` | `ROLE_ADMIN` | Publish/unpublish results (requires `COMPLETED` election) |
| `POST` | `/api/elections/{id}/candidates` | `ROLE_ADMIN` | Assign candidate with ballot number & position title |
| `DELETE` | `/api/elections/{id}/candidates/{candidateId}` | `ROLE_ADMIN` | Remove candidate from ballot |

---

## 5. Candidates (`/api/candidates`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/candidates` | `ROLE_ADMIN` | Create candidate profile |
| `GET` | `/api/candidates` | Authenticated | List all candidates |
| `GET` | `/api/candidates/{id}` | Authenticated | Get candidate profile |
| `PUT` | `/api/candidates/{id}` | `ROLE_ADMIN` | Update candidate details |
| `POST` | `/api/candidates/{id}/photo` | `ROLE_ADMIN` | Upload candidate photo (`multipart/form-data`, PNG/JPG/WebP <= 5MB) |
| `DELETE` | `/api/candidates/{id}` | `ROLE_ADMIN` | Delete unassigned candidate |

---

## 6. Voting (`/api/votes`) — Requires `ROLE_VOTER`

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/votes/eligibility` | List elections with voter verification, time-window, and `hasVoted` status |
| `POST` | `/api/votes/cast` | Cast vote (`{ "electionId": 1, "candidateId": 2 }`). Validates verification, active window, and prevents duplicate votes (`409`). |
| `GET` | `/api/votes/status` | Return voter's participation history and receipt codes (never candidate choices) |

---

## 7. Results & Analytics (`/api/results`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/results/{electionId}` | Authenticated | Returns tallies, percentages, turnout, winner/tie. Voters only see results when `publishResults = true` (`403` otherwise). |
| `GET` | `/api/results/{electionId}/analytics` | Authenticated | Results + hourly vote submission timeline |
| `GET` | `/api/results/{electionId}/export/csv` | Authenticated | Download election result CSV report |

---

## 8. Notifications (`/api/notifications`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/notifications` | Authenticated | List recent notifications for current user |
| `PATCH` | `/api/notifications/{id}/read` | Authenticated | Mark notification as read |
| `PATCH` | `/api/notifications/read-all` | Authenticated | Mark all notifications as read |
