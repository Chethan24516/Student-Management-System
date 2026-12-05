-- Optional: Spring Boot creates these tables automatically (ddl-auto=update).
-- Use this script if you prefer to create the schema manually in MySQL Workbench.
CREATE DATABASE IF NOT EXISTS college_sms;
USE college_sms;

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(255) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  role ENUM('ADMIN','TEACHER','STUDENT') NOT NULL,
  enabled BIT NOT NULL,
  created_at DATETIME(6)
);
CREATE TABLE students (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  full_name VARCHAR(255) NOT NULL,
  roll_number VARCHAR(255) NOT NULL UNIQUE,
  department VARCHAR(255) NOT NULL,
  study_year INT NOT NULL,
  section VARCHAR(10) NOT NULL,
  phone VARCHAR(20),
  qr_token VARCHAR(255) NOT NULL UNIQUE,
  FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE student_profile_photos (
  student_id BIGINT PRIMARY KEY,
  image_data LONGBLOB NOT NULL,
  content_type VARCHAR(20) NOT NULL,
  FOREIGN KEY (student_id) REFERENCES students(id)
);
CREATE TABLE teachers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  full_name VARCHAR(255) NOT NULL,
  employee_id VARCHAR(255) NOT NULL UNIQUE,
  department VARCHAR(255) NOT NULL,
  phone VARCHAR(20),
  FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE teacher_profile_photos (
  teacher_id BIGINT PRIMARY KEY,
  image_data LONGBLOB NOT NULL,
  content_type VARCHAR(20) NOT NULL,
  FOREIGN KEY (teacher_id) REFERENCES teachers(id)
);
CREATE TABLE email_otps (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(255) NOT NULL,
  otp_hash VARCHAR(255) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  used BIT NOT NULL DEFAULT 0
);
CREATE TABLE attendance_sessions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  teacher_id BIGINT NOT NULL,
  department VARCHAR(255) NOT NULL,
  study_year INT NOT NULL,
  section VARCHAR(10) NOT NULL,
  subject VARCHAR(255) NOT NULL,
  started_at DATETIME(6) NOT NULL,
  closed_at DATETIME(6),
  status ENUM('ACTIVE','CLOSED') NOT NULL,
  FOREIGN KEY (teacher_id) REFERENCES teachers(id)
);
CREATE TABLE attendance (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  marked_at DATETIME(6) NOT NULL,
  UNIQUE KEY uq_session_student (session_id, student_id),
  FOREIGN KEY (session_id) REFERENCES attendance_sessions(id),
  FOREIGN KEY (student_id) REFERENCES students(id)
);
CREATE TABLE events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(255) NOT NULL,
  description TEXT,
  event_date DATE NOT NULL,
  venue VARCHAR(200),
  created_at DATETIME(6)
);
CREATE TABLE announcements (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(255) NOT NULL,
  message TEXT NOT NULL,
  created_at DATETIME(6)
);
