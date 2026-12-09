-- ============================================================================
-- Advanced Online Election System - Sample Reference Seed Script (MySQL 8)
-- ============================================================================
-- Security Note:
--   This SQL script intentionally contains NO hardcoded passwords or secrets.
--   When DEMO_SEED_ENABLED=true, Spring Boot's DataInitializer automatically
--   seeds demo admin/voter accounts using BCrypt hashes derived from your
--   DEMO_ADMIN_PASSWORD and DEMO_VOTER_PASSWORD environment variables.
-- ============================================================================

USE online_election_db;

INSERT IGNORE INTO roles (name, description) VALUES
  ('ROLE_ADMIN', 'Election administrator with full governance and configuration access'),
  ('ROLE_VOTER', 'Registered voter eligible to participate in verified elections');

INSERT INTO candidates (full_name, party_name, biography, manifesto, status)
SELECT 'Claire Sterling', 'Unity Civic Alliance',
       'Former Student Senate Treasurer with 4 years of campus governance experience.',
       'Transparent student budget portals, expanded 24/7 library access, and digital civic participation.',
       'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM candidates);

INSERT INTO candidates (full_name, party_name, biography, manifesto, status)
SELECT 'Liam Thorne', 'Future Forward Coalition',
       'Computer Science graduate lead focused on campus infrastructure and green transit.',
       'Solar micro-grid expansion, modernized lab equipment grants, and tuition fee transparency.',
       'ACTIVE'
WHERE (SELECT COUNT(*) FROM candidates) = 1;
