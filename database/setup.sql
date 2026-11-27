-- =============================================================
-- DATABASE SETUP SCRIPT
-- Computer Equipment Management System
--
-- Creates the application database and a dedicated MySQL user.
-- JPA/EclipseLink generates the tables automatically on first
-- deployment (eclipselink.ddl-generation = create-tables).
--
-- Usage:
--   mysql -u root -p < database/setup.sql
-- =============================================================

CREATE DATABASE IF NOT EXISTS computer_equipment
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- Optional: create a dedicated application user instead of using root.
-- Uncomment and set a strong password before running.
--
-- CREATE USER IF NOT EXISTS 'ce_app'@'localhost' IDENTIFIED BY 'change_me';
-- GRANT ALL PRIVILEGES ON computer_equipment.* TO 'ce_app'@'localhost';
-- FLUSH PRIVILEGES;
