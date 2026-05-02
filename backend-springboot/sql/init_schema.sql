CREATE DATABASE IF NOT EXISTS `pet_clinic` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `pet_clinic`;

CREATE TABLE IF NOT EXISTS `pet_profiles` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(80) NOT NULL,
  `species` VARCHAR(30) NOT NULL DEFAULT 'unknown',
  `breed` VARCHAR(80) NULL,
  `gender` VARCHAR(10) NULL,
  `birth_date` DATE NULL,
  `owner_name` VARCHAR(80) NOT NULL,
  `owner_phone` VARCHAR(30) NULL,
  `notes` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `recognition_records` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `pet_id` INT NULL,
  `image_path` VARCHAR(512) NOT NULL,
  `predicted_breed` VARCHAR(80) NOT NULL,
  `confidence` FLOAT NOT NULL DEFAULT 0,
  `model_name` VARCHAR(120) NOT NULL DEFAULT 'unknown',
  `inference_ms` FLOAT NULL,
  `extra_json` JSON NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_recognition_pet_id` (`pet_id`),
  CONSTRAINT `fk_recognition_pet`
    FOREIGN KEY (`pet_id`) REFERENCES `pet_profiles` (`id`)
    ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `medical_records` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `pet_id` INT NOT NULL,
  `recognition_id` INT NULL,
  `visit_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `symptoms` TEXT NULL,
  `diagnosis_summary` TEXT NULL,
  `treatment_notes` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_medical_recognition` (`recognition_id`),
  KEY `idx_medical_pet_id` (`pet_id`),
  CONSTRAINT `fk_medical_pet`
    FOREIGN KEY (`pet_id`) REFERENCES `pet_profiles` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_medical_recognition`
    FOREIGN KEY (`recognition_id`) REFERENCES `recognition_records` (`id`)
    ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `diagnosis_records` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `medical_record_id` INT NOT NULL,
  `doctor_name` VARCHAR(80) NOT NULL,
  `diagnosis_result` TEXT NOT NULL,
  `advice` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_diagnosis_medical_record_id` (`medical_record_id`),
  CONSTRAINT `fk_diagnosis_medical`
    FOREIGN KEY (`medical_record_id`) REFERENCES `medical_records` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `user_accounts` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password_hash` VARCHAR(120) NOT NULL,
  `role` VARCHAR(16) NOT NULL DEFAULT 'STAFF',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `avatar_path` VARCHAR(255) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_user_accounts_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `user_action_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `actor_id` INT NOT NULL,
  `actor_username` VARCHAR(64) NOT NULL,
  `actor_role` VARCHAR(16) NOT NULL,
  `action` VARCHAR(80) NOT NULL,
  `target_user_id` INT NULL,
  `target_username` VARCHAR(64) NULL,
  `request_method` VARCHAR(10) NULL,
  `request_path` VARCHAR(200) NULL,
  `request_ip` VARCHAR(64) NULL,
  `user_agent` TEXT NULL,
  `detail_json` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_action_actor_role` (`actor_role`),
  KEY `idx_user_action_actor_username` (`actor_username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
