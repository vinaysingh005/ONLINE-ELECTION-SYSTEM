-- ============================================================================
-- Advanced Online Election System - Sample Reference Data (MySQL 8)
-- ============================================================================
-- Note: On backend startup with DEMO_SEED_ENABLED=true, the Spring Boot
-- DataInitializer automatically seeds roles, demo admin, demo voters,
-- sample elections, candidates, and demo ballots using BCrypt hashes generated
-- from your environment variables (DEMO_ADMIN_PASSWORD / DEMO_VOTER_PASSWORD).
--
-- This SQL file provides idempotent role seeding and sample structure if you
-- wish to inspect or seed roles directly in MySQL.
-- ============================================================================

USE online_election_db;

INSERT IGNORE INTO roles (name, description) VALUES
  ('ROLE_ADMIN', 'Election administrator with full governance and configuration access'),
  ('ROLE_VOTER', 'Registered voter eligible to participate in verified elections');
