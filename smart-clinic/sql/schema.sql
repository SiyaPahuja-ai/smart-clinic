CREATE TABLE IF NOT EXISTS patients (
 patient_id INT AUTO_INCREMENT PRIMARY KEY,
 full_name VARCHAR(80) NOT NULL,
 age INT NOT NULL CHECK (age BETWEEN 0 AND 120),
 gender CHAR(1), phone VARCHAR(15) NOT NULL UNIQUE,
 address VARCHAR(150), blood_group VARCHAR(3),
 registered_on DATE NOT NULL);
CREATE TABLE IF NOT EXISTS doctors (
 doctor_id INT AUTO_INCREMENT PRIMARY KEY,
 full_name VARCHAR(80) NOT NULL, code VARCHAR(5) NOT NULL UNIQUE,
 specialization VARCHAR(40) NOT NULL, fee DECIMAL(8,2) NOT NULL,
 shift_start TIME NOT NULL, shift_end TIME NOT NULL, slot_minutes INT DEFAULT 15,
 active TINYINT NOT NULL DEFAULT 1);
CREATE TABLE IF NOT EXISTS appointments (
 appt_id INT AUTO_INCREMENT PRIMARY KEY,
 patient_id INT NOT NULL, doctor_id INT NOT NULL,
 visit_date DATE NOT NULL, slot_start DATETIME NULL,
 status ENUM('SCHEDULED','CHECKED_IN','IN_CONSULTATION','COMPLETED','CANCELLED','NO_SHOW','RESCHEDULED') NOT NULL DEFAULT 'SCHEDULED',
 priority TINYINT NOT NULL DEFAULT 2, token_no INT NULL,
 checkin_time DATETIME NULL, start_time DATETIME NULL, end_time DATETIME NULL,
 reason VARCHAR(120) NULL,
 created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uq_slot (doctor_id, slot_start),
 UNIQUE KEY uq_token (doctor_id, visit_date, token_no),
 FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
 FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id));
CREATE TABLE IF NOT EXISTS consultations (
 consult_id INT AUTO_INCREMENT PRIMARY KEY, appt_id INT NOT NULL UNIQUE,
 diagnosis VARCHAR(200), prescription TEXT, notes TEXT,
 follow_up_date DATE NULL, fee_charged DECIMAL(8,2), completed_at DATETIME NOT NULL,
 FOREIGN KEY (appt_id) REFERENCES appointments(appt_id));
CREATE TABLE IF NOT EXISTS users (
 user_id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30) NOT NULL UNIQUE,
 password_hash CHAR(64) NOT NULL, salt VARCHAR(32) NOT NULL,
 role ENUM('ADMIN','RECEPTIONIST','DOCTOR') NOT NULL,
 doctor_id INT NULL, must_change TINYINT NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS audit_log (
 log_id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30), action VARCHAR(40),
 entity VARCHAR(30), entity_id INT, logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
