-- One-time MySQL setup for Expense Tracker.
-- Run as a MySQL admin user, e.g.:  mysql -u root -p < docs/database-setup.sql
-- Replace 'change-me' with a strong password, and put the same value in DB_PASSWORD.
-- The tables themselves are created automatically by Flyway when the app starts.

CREATE DATABASE IF NOT EXISTS expense_tracker
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'expense_user'@'localhost' IDENTIFIED BY 'change-me';

-- Least privilege: the app user can only touch its own database
GRANT ALL PRIVILEGES ON expense_tracker.* TO 'expense_user'@'localhost';
FLUSH PRIVILEGES;
