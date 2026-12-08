# College Student Management System

Java Spring Boot + MySQL backend, React (Vite) frontend. JWT auth with three roles (Admin, Teacher, Student),
email OTP verification for students, and classroom attendance by QR code.

```
college-sms/
  backend/    Spring Boot 3.2, Java 17, Maven
  frontend/   React 18 + Vite
  database/   schema.sql (optional, tables are auto-created)
  postman/    College-SMS.postman_collection.json (Phase 10 API test suite)
```

## 1. Run the backend (STS or terminal)
1. Install JDK 17 and MySQL. Make sure MySQL is running.
2. Copy `backend/src/main/resources/application.properties.example` to `backend/src/main/resources/application.properties`.
3. Set `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` in the backend process environment.
   Generate a private `JWT_SECRET` of at least 32 random bytes; for example, in PowerShell:
   ```powershell
   $bytes = New-Object byte[] 32
   [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
   ```
   The example configuration uses the local database `college_sms_1`; edit its JDBC URL if needed. Keep
   `application.properties` private and never commit credentials.
4. In STS: File > Import > Existing Maven Projects > select `backend`, then right-click `SmsApplication` > Run As > Java Application.
   Or in a terminal: `cd backend && mvn spring-boot:run`
5. On first start, the configured `ADMIN_EMAIL` and `ADMIN_PASSWORD` are used to create the admin account.

### Existing databases and profile photos
The profile photo column must be `LONGBLOB` to store images up to the application's 5 MB limit.
Hibernate's `update` setting does not widen an existing column, so run
`database/migrations/2026-12-04-expand-profile-photo-image-data.sql` against an existing database before uploading.
This only widens the column and preserves any photos already stored.
Alternatively, run this statement while connected to the app's database:

```sql
ALTER TABLE student_profile_photos
    MODIFY COLUMN image_data LONGBLOB NOT NULL;
```
Teachers can upload their own profile photos from **My profile** in the teacher navigation. For existing databases
where Hibernate schema updates are disabled, apply `database/migrations/2026-12-04-add-teacher-profile-photos.sql`.

### Email OTP
Email delivery is disabled by default; OTPs are printed in the backend console. To enable email, configure SMTP
credentials. For Gmail, enable 2-Step Verification and create a Google App Password (do not use your regular Gmail
password). Set these environment variables before starting the backend:

PowerShell:
```powershell
$env:MAIL_ENABLED = "true"
$env:MAIL_USERNAME = "you@gmail.com"
$env:MAIL_PASSWORD = "your-16-character-app-password"
$env:MAIL_FROM = $env:MAIL_USERNAME
cd backend
mvn spring-boot:run
```

In STS, set the same variables under **Run Configurations > Environment** before launching `SmsApplication`.
For local console-only testing, leave `MAIL_ENABLED` unset or set it to `false`.
For an unverified account, use **Resend OTP** after starting the backend with the mail settings.
OTP rules: 6 digits, valid 5 minutes, max 5 incorrect attempts per code (then request a new one).

To reset an existing local admin password, set `ADMIN_EMAIL` to that account's email and `ADMIN_PASSWORD`
to the new password in the backend process environment, then run this once:
```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--reset-admin-password"
```
This only resets an existing admin account. Stop the process after the reset message and restart normally
without the reset flag. Never commit credentials.

## 2. Run the frontend
```
cd frontend
npm install
npm run dev          # http://localhost:5173  (proxies /api to localhost:8080)
```
Scanning from a phone: browsers only allow the camera on https or localhost. Run `npm run dev:https`, then open
`https://<your-computer-ip>:5173` on the phone (accept the certificate warning). A laptop webcam works on localhost.

## 3. Try the whole flow
1. Log in as admin > Teachers > Add teacher (e.g. Computer Science).
2. Register as a student at `/student/register`, enter the OTP (from your email or the backend console), then log in.
3. Student > My pass shows the personal QR code. Student > My profile lets students upload a PNG/JPEG photo
   (up to 5 MB); their name, email, student ID, department, year, section, and phone appear below it.
   Teachers can upload and edit their own photo from **My profile** in the teacher navigation.
4. Log in as the teacher > Take attendance > enter the same department / year / section / subject >
   Start session > Start camera and scan the student's pass (or paste the QR value).
   A second scan of the same student is rejected. Close the session when done.
5. Student > My pass shows the attendance percentage; Attendance history lists each class.
6. Admin > Attendance shows every classroom session.

## API summary
| Area | Endpoints |
|---|---|
| Auth (public) | `POST /api/auth/register`, `/verify-otp`, `/resend-otp`, `/login` |
| Admin | `GET/PUT/DELETE /api/admin/students[/{id}]`, `GET/POST/PUT/DELETE /api/admin/teachers[/{id}]`, `GET /api/admin/attendance/sessions[/{id}/records]`, `POST/PUT/DELETE /api/admin/events`, `/api/admin/announcements` |
| Teacher | `GET /api/teacher/profile`, `GET/PUT /api/teacher/profile/photo`, `GET /api/teacher/students?department&year&section`, `POST /api/teacher/sessions`, `GET /sessions/active`, `GET /sessions`, `POST /sessions/{id}/scan`, `GET /sessions/{id}/records`, `POST /sessions/{id}/close` |
| Student | `GET /api/student/profile`, `GET/PUT /api/student/profile/photo`, `/qr`, `/attendance`, `/attendance/summary` |
| Any logged-in user | `GET /api/events`, `GET /api/announcements` |

Send `Authorization: Bearer <token>` (from the login response) on every call except `/api/auth/**`.

## Postman test checklist (Phase 10)
Import [postman/College-SMS.postman_collection.json](postman/College-SMS.postman_collection.json) into Postman (or run automated integration tests with `cd backend && mvn test`):
Register + OTP > login as student / teacher / admin > call an admin URL with a student token (expect 403) >
CRUD students and teachers > start session, scan, scan again (expect 409), close, scan on closed session (expect 400) >
`GET /api/student/attendance/summary` > events and announcements CRUD.

## How attendance works
- Each student has a unique random `qr_token` (shown as a QR code on their pass).
- A scan is validated in Spring Boot: the token must exist, the session must be open and owned by the teacher,
  the student must belong to the session's department/year/section, and the pair (session, student) must be new
  (also enforced by a unique database constraint).
- Percentage = classes attended / classes held for the student's own department, year and section, overall and per subject.
- QR attendance is for classroom sessions only; events have no attendance.
# Student-Management-System
