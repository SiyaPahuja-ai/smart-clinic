CREATE TABLE IF NOT EXISTS patients (
 patient_id INTEGER PRIMARY KEY AUTOINCREMENT,
 full_name TEXT NOT NULL,
 age INTEGER NOT NULL CHECK (age BETWEEN 0 AND 120),
 gender TEXT, phone TEXT NOT NULL UNIQUE,
 address TEXT, blood_group TEXT,
 registered_on DATE NOT NULL);
CREATE TABLE IF NOT EXISTS doctors (
 doctor_id INTEGER PRIMARY KEY AUTOINCREMENT,
 full_name TEXT NOT NULL, code TEXT NOT NULL UNIQUE,
 specialization TEXT NOT NULL, fee REAL NOT NULL,
 shift_start TIME NOT NULL, shift_end TIME NOT NULL, slot_minutes INTEGER DEFAULT 15,
 active INTEGER NOT NULL DEFAULT 1);
CREATE TABLE IF NOT EXISTS appointments (
 appt_id INTEGER PRIMARY KEY AUTOINCREMENT,
 patient_id INTEGER NOT NULL REFERENCES patients(patient_id),
 doctor_id INTEGER NOT NULL REFERENCES doctors(doctor_id),
 visit_date DATE NOT NULL, slot_start DATETIME NULL,
 status TEXT NOT NULL DEFAULT 'SCHEDULED',
 priority INTEGER NOT NULL DEFAULT 2, token_no INTEGER NULL,
 checkin_time DATETIME NULL, start_time DATETIME NULL, end_time DATETIME NULL,
 reason TEXT NULL,
 created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 UNIQUE (doctor_id, slot_start),
 UNIQUE (doctor_id, visit_date, token_no));
CREATE TABLE IF NOT EXISTS consultations (
 consult_id INTEGER PRIMARY KEY AUTOINCREMENT, appt_id INTEGER NOT NULL UNIQUE REFERENCES appointments(appt_id),
 diagnosis TEXT, prescription TEXT, notes TEXT,
 follow_up_date DATE NULL, fee_charged REAL, completed_at DATETIME NOT NULL);
CREATE TABLE IF NOT EXISTS users (
 user_id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE,
 password_hash TEXT NOT NULL, salt TEXT NOT NULL,
 role TEXT NOT NULL, doctor_id INTEGER NULL, must_change INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS audit_log (
 log_id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT, action TEXT,
 entity TEXT, entity_id INTEGER, logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
