-- ===================================================================
-- Health Data Management and Informatics System
-- Database Schema Definition (MySQL 8.0+ / MariaDB)
-- ===================================================================

CREATE DATABASE IF NOT EXISTS `health_db` 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE `health_db`;

-- Disable foreign key checks for clean recreation
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `ai_report_explanations`;
DROP TABLE IF EXISTS `medical_reports`;
DROP TABLE IF EXISTS `health_records`;
DROP TABLE IF EXISTS `appointments`;
DROP TABLE IF EXISTS `patients`;
DROP TABLE IF EXISTS `users`;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Patients Table
CREATE TABLE `patients` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `patient_name` VARCHAR(100) NOT NULL,
    `age` INT NOT NULL,
    `gender` VARCHAR(10) NOT NULL,
    `phone` VARCHAR(20) NOT NULL,
    `email` VARCHAR(100) NULL,
    `address` VARCHAR(255) NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Users Table (ADMIN, STAFF, and PATIENT authentication)
CREATE TABLE `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `role` VARCHAR(20) NOT NULL,
    `patient_id` BIGINT NULL UNIQUE,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_user_patient`
        FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Appointments Table
CREATE TABLE `appointments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `patient_id` BIGINT NOT NULL,
    `appointment_date` DATE NOT NULL,
    `appointment_time` TIME NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    `description` VARCHAR(255) NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_appointment_patient` 
        FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`) 
        ON DELETE CASCADE 
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Health Records Table
CREATE TABLE `health_records` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `patient_id` BIGINT NOT NULL,
    `visit_date` DATE NOT NULL,
    `medical_notes` TEXT NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_record_patient` 
        FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`) 
        ON DELETE CASCADE 
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Medical Reports Table (uploaded PDF / PNG / JPG / WEBP reports)
CREATE TABLE `medical_reports` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `patient_id` BIGINT NOT NULL,
    `file_name` VARCHAR(255) NOT NULL,
    `content_type` VARCHAR(100) NOT NULL,
    `file_size` BIGINT NOT NULL,
    `report_type` VARCHAR(20) NOT NULL,
    `file_data` LONGBLOB NOT NULL,
    `description` VARCHAR(500) NULL,
    `uploaded_by` VARCHAR(50) NULL,
    `uploaded_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_medical_report_patient`
        FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. AI Report Explanations Table (stores structured AI explanations, NOT raw PDFs)
CREATE TABLE `ai_report_explanations` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `patient_id` BIGINT NULL,
    `report_id` BIGINT NULL,
    `uploaded_by` VARCHAR(50) NULL,
    `file_name` VARCHAR(255) NOT NULL,
    `page_count` INT NOT NULL DEFAULT 1,
    `out_of_range_count` INT NOT NULL DEFAULT 0,
    `hinglish_included` BOOLEAN NOT NULL DEFAULT FALSE,
    `truncated` BOOLEAN NOT NULL DEFAULT FALSE,
    `summary` TEXT NOT NULL,
    `patient_friendly_explanation` TEXT NOT NULL,
    `hinglish_explanation` TEXT NULL,
    `explanation_json` LONGTEXT NOT NULL,
    `analyzed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_ai_report_patient`
        FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    CONSTRAINT `fk_ai_report_medical_report`
        FOREIGN KEY (`report_id`) REFERENCES `medical_reports` (`id`)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Indexes for performance
CREATE INDEX `idx_patient_phone` ON `patients` (`phone`);
CREATE INDEX `idx_appointment_date_time` ON `appointments` (`appointment_date`, `appointment_time`);
CREATE INDEX `idx_record_visit_date` ON `health_records` (`visit_date`);
CREATE INDEX `idx_medical_report_patient` ON `medical_reports` (`patient_id`);
CREATE INDEX `idx_ai_report_patient` ON `ai_report_explanations` (`patient_id`);
CREATE INDEX `idx_ai_report_report` ON `ai_report_explanations` (`report_id`);
CREATE INDEX `idx_ai_report_analyzed_at` ON `ai_report_explanations` (`analyzed_at`);
