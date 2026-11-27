-- =============================================================
-- DATABASE RESET SCRIPT (DEVELOPMENT ONLY)
-- Computer Equipment Management System
--
-- WARNING: This DROPS the entire database and all its data.
--          Use only during development when you need a clean state.
--
-- Usage:
--   1. Stop GlassFish (releases the connection pool).
--   2. Run:  mysql -u root -p < database/reset.sql
--   3. Start GlassFish and redeploy the WAR.
--   4. JPA recreates all tables automatically.
-- =============================================================

DROP DATABASE IF EXISTS computer_equipment;

CREATE DATABASE computer_equipment
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;
