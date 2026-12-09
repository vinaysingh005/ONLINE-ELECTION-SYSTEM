# Database Design & Architecture

## 1. Overview

The **Advanced Online Election System** uses a normalized **MySQL 8** relational schema (`InnoDB`, `utf8mb4_unicode_ci`) designed to separate **authentication**, **voter eligibility**, **election configuration**, **ballot participation**, **decoupled vote choices**, and **security auditing**.

---

## 2. Entity Relationship Diagram

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to
    users ||--o| voters : registers_as
    users ||--o{ elections : creates
    users ||--o{ audit_logs : performs
    users ||--o{ notifications : receives
    users ||--o{ password_reset_tokens : requests

    elections ||--o{ election_candidates : includes
    candidates ||--o{ election_candidates : participates_in

    voters ||--o{ voter_election_status : participates
    elections ||--o{ voter_election_status : tracks

    elections ||--o{ votes : collects
    candidates ||--o{ votes : receives
```

---

## 3. Core Tables & Constraints

| Table | Purpose | Key Constraints & Indexes |
| --- | --- | --- |
| `users` | Login credentials & account status | `UNIQUE(email)`, `INDEX(status)` |
| `roles` | Authorization roles (`ROLE_ADMIN`, `ROLE_VOTER`) | `UNIQUE(name)` |
| `user_roles` | Many-to-many user-role mapping | Composite PK `(user_id, role_id)`, FKs |
| `voters` | Voter profile & eligibility status | `UNIQUE(user_id)`, `UNIQUE(voter_id_number)`, `INDEX(eligibility_status)` |
| `elections` | Election metadata, schedule, lifecycle status | `CHECK(end_date > start_date)`, `INDEX(status)`, `INDEX(start_date, end_date)` |
| `candidates` | Candidate biographical & manifesto profiles | `INDEX(status)` |
| `election_candidates` | Assigns candidates to elections with ballot numbers | `UNIQUE(election_id, candidate_id)`, `UNIQUE(election_id, ballot_number)` |
| `voter_election_status` | Tracks eligibility, `has_voted`, `voted_at`, `receipt_code` | `UNIQUE(voter_id, election_id)`, `UNIQUE(receipt_code)` |
| `votes` | Decoupled ballot choices (`election_id`, `candidate_id`, `ballot_token_hash`) | `UNIQUE(ballot_token_hash)`, `INDEX(election_id, candidate_id)` |
| `audit_logs` | Security & administrative activity trail | `INDEX(action)`, `INDEX(created_at)` |
| `notifications` | User-facing system & eligibility alerts | `INDEX(user_id, is_read)` |
| `password_reset_tokens` | SHA-256 hashed reset tokens with expiry | `UNIQUE(token_hash)`, `INDEX(expires_at)` |

---

## 4. Academic Demo Ballot Separation & Security Limitations

### How Ballot Separation Is Implemented
Inside `VotingService.castVote(...)` (`@Transactional`):
1. A pessimistic row lock (`SELECT ... FOR UPDATE`) is acquired on `voter_election_status` for `(voter_id, election_id)`.
2. If `has_voted` is already `true`, the transaction aborts with HTTP `409 Conflict`.
3. `voter_election_status` is updated with `has_voted = true`, `voted_at`, and a random `receipt_code` (with **no** candidate reference).
4. A separate `votes` row is inserted containing **only** `(election_id, candidate_id, ballot_token_hash, cast_at)` — there is **no `voter_id` or `user_id` column** in `votes`, and the audit log omits both `candidate_id` and `receipt_code`.

### Documented Educational-Demo Limitations
This is an academic/demonstration web architecture and **does not** provide cryptographic end-to-end verifiability or tamper-proof public election guarantees:
- **Timestamp Correlation Risk**: Because `voter_election_status.voted_at` and `votes.cast_at` are both recorded in the same transaction, a privileged database administrator inspecting low-traffic timestamps could theoretically infer correlations.
- **Database Trust Assumption**: A host/DBA with root database or server memory access could alter data or intercept requests before decoupling.
- **No Mix-Net / Homomorphic Encryption**: Production verifiable e-voting requires cryptographic protocols (e.g., Helios, ElectionGuard, zero-knowledge proofs, distributed threshold decryption) beyond a standard Spring Boot + MySQL CRUD stack.
