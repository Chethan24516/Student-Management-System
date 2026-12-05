CREATE TABLE IF NOT EXISTS teacher_profile_photos (
  teacher_id BIGINT PRIMARY KEY,
  image_data LONGBLOB NOT NULL,
  content_type VARCHAR(20) NOT NULL,
  FOREIGN KEY (teacher_id) REFERENCES teachers(id)
);
