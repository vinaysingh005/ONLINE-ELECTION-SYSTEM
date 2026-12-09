-- ============================================================================
-- Migration 002: Seed Roles & Sample Candidate/Election Reference Catalog
-- Target: Supabase PostgreSQL 17 (`election` schema)
-- ============================================================================
-- Security Note:
--   This script intentionally contains NO user passwords or secrets.
--   Demo admin/voter accounts with BCrypt password hashes are seeded by the
--   Spring Boot DataInitializer using DEMO_ADMIN_PASSWORD and DEMO_VOTER_PASSWORD
--   environment variables when DEMO_SEED_ENABLED=true.
-- ============================================================================

INSERT INTO election.roles (name, description) VALUES
  ('ROLE_ADMIN', 'Election administrator with full governance and configuration access'),
  ('ROLE_VOTER', 'Registered voter eligible to participate in verified elections')
ON CONFLICT (name) DO NOTHING;

-- Sample candidates (idempotent insert when candidates table is empty)
INSERT INTO election.candidates (full_name, party_name, biography, manifesto, status)
SELECT v.full_name, v.party_name, v.biography, v.manifesto, v.status
FROM (VALUES
  ('Claire Sterling', 'Unity Civic Alliance',
   'Former Student Senate Treasurer with 4 years of campus governance experience.',
   'Transparent student budget portals, expanded 24/7 library access, and digital civic participation.',
   'ACTIVE'),
  ('Liam Thorne', 'Future Forward Coalition',
   'Computer Science graduate lead focused on campus infrastructure and green transit.',
   'Solar micro-grid expansion, modernized lab equipment grants, and tuition fee transparency.',
   'ACTIVE'),
  ('Nadia Al-Mansoor', 'Academic Reform Party',
   'Policy researcher advocating for mental health resources and research fellowships.',
   'Doubling undergraduate research stipends and universal campus wellness counseling.',
   'ACTIVE')
) AS v(full_name, party_name, biography, manifesto, status)
WHERE NOT EXISTS (SELECT 1 FROM election.candidates);
