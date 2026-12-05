package com.college.sms;

import static org.hamcrest.Matchers.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.college.sms.model.EmailOtp;
import com.college.sms.repository.EmailOtpRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmsEndToEndTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmailOtpRepository otps;
    @Autowired PasswordEncoder encoder;

    private String login(String email, String password) throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return json.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private void seedKnownOtp(String email, String code, LocalDateTime expiresAt) {
        otps.findByEmailAndUsedFalse(email).forEach(o -> { o.setUsed(true); otps.save(o); });
        EmailOtp otp = new EmailOtp();
        otp.setEmail(email);
        otp.setOtpHash(encoder.encode(code));
        otp.setExpiresAt(expiresAt);
        otps.save(otp);
    }

    private byte[] createPng() throws Exception {
        BufferedImage image = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(0);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setRGB(x, y, 0xff000000 | random.nextInt(0x01000000));
            }
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    @Test
    void fullEndToEndWorkflow() throws Exception {
        // 1. Unauthenticated requests are rejected with 401
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());

        // 2. Seeded admin logs in and manages teachers, events, announcements
        String adminToken = login("admin@college.edu", "Admin@123");

        String teacherPayload = """
                {
                  "fullName": "Dr. Anita Rao",
                  "email": "anita@college.edu",
                  "password": "Password123",
                  "employeeId": "EMP-101",
                  "department": "Computer Science",
                  "phone": "9876543210"
                }
                """;
        MvcResult teacherRes = mvc.perform(post("/api/admin/teachers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(teacherPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value("EMP-101"))
                .andReturn();
        long teacherId = json.readTree(teacherRes.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/admin/teachers/" + teacherId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Dr. Anita Rao",
                                  "email": "anita@college.edu",
                                  "employeeId": "EMP-101",
                                  "department": "Computer Science",
                                  "phone": "9999999999"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("9999999999"));

        // Event & Announcement CRUD
        MvcResult eventRes = mvc.perform(post("/api/admin/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Tech Symposium",
                                  "description": "Annual coding showcase",
                                  "eventDate": "2026-12-20",
                                  "venue": "Main Auditorium"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long eventId = json.readTree(eventRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult noticeRes = mvc.perform(post("/api/admin/announcements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Semester Exams",
                                  "message": "Timetable published on notice board."
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long noticeId = json.readTree(noticeRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Student registration + OTP verification (5 attempt limit + expiry + resend + verify)
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Rahul Verma",
                                  "email": "rahul@college.edu",
                                  "password": "Password123",
                                  "rollNumber": "CS2026-01",
                                  "department": "Computer Science",
                                  "year": 2,
                                  "section": "A",
                                  "phone": "9123456780"
                                }
                                """))
                .andExpect(status().isOk());

        // Second student in a different section for cross-class QR rejection test
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Priya Nair",
                                  "email": "priya@college.edu",
                                  "password": "Password123",
                                  "rollNumber": "CS2026-02",
                                  "department": "Computer Science",
                                  "year": 2,
                                  "section": "B",
                                  "phone": "9123456781"
                                }
                                """))
                .andExpect(status().isOk());

        // Login before OTP verification returns 403
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rahul@college.edu\",\"password\":\"Password123\"}"))
                .andExpect(status().isForbidden());

        // Expired OTP fails
        seedKnownOtp("rahul@college.edu", "123456", LocalDateTime.now().minusMinutes(1));
        mvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rahul@college.edu\",\"otp\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("expired")));

        // 5 incorrect attempts lock out the active OTP
        seedKnownOtp("rahul@college.edu", "654321", LocalDateTime.now().plusMinutes(5));
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"rahul@college.edu\",\"otp\":\"000000\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rahul@college.edu\",\"otp\":\"654321\"}"))
                .andExpect(status().isTooManyRequests());

        // Resend + verify active OTP
        mvc.perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rahul@college.edu\"}"))
                .andExpect(status().isOk());
        seedKnownOtp("rahul@college.edu", "246810", LocalDateTime.now().plusMinutes(5));
        mvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rahul@college.edu\",\"otp\":\"246810\"}"))
                .andExpect(status().isOk());

        seedKnownOtp("priya@college.edu", "112233", LocalDateTime.now().plusMinutes(5));
        mvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"priya@college.edu\",\"otp\":\"112233\"}"))
                .andExpect(status().isOk());

        // 4. Student & Teacher login + RBAC checks
        String studentToken = login("rahul@college.edu", "Password123");
        String priyaToken = login("priya@college.edu", "Password123");
        String teacherToken = login("anita@college.edu", "Password123");

        mvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rahul Verma"))
                .andExpect(jsonPath("$.rollNumber").value("CS2026-01"))
                .andExpect(jsonPath("$.department").value("Computer Science"));
        mvc.perform(get("/api/student/profile/photo").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/teacher/profile").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dr. Anita Rao"))
                .andExpect(jsonPath("$.employeeId").value("EMP-101"));
        mvc.perform(get("/api/teacher/profile/photo").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isNotFound());

        byte[] profilePhoto = createPng();
        assertThat(profilePhoto.length, greaterThan(65_535));
        MockMultipartFile teacherImage = new MockMultipartFile(
                "file", "teacher-profile.png", MediaType.IMAGE_PNG_VALUE, profilePhoto);
        mvc.perform(multipart("/api/teacher/profile/photo")
                        .file(teacherImage)
                        .header("Authorization", "Bearer " + teacherToken)
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/teacher/profile/photo").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(profilePhoto));
        mvc.perform(get("/api/teacher/profile/photo").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        MockMultipartFile image = new MockMultipartFile(
                "file", "profile.png", MediaType.IMAGE_PNG_VALUE, profilePhoto);
        mvc.perform(multipart("/api/student/profile/photo")
                        .file(image)
                        .header("Authorization", "Bearer " + studentToken)
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/student/profile/photo").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(profilePhoto));

        MockMultipartFile invalidImage = new MockMultipartFile(
                "file", "profile.png", MediaType.IMAGE_PNG_VALUE, "not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/student/profile/photo")
                        .file(invalidImage)
                        .header("Authorization", "Bearer " + studentToken)
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/profile/photo").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(profilePhoto));

        mvc.perform(get("/api/admin/students").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/teacher/sessions").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/teachers").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());

        // Shared events & announcements accessible to all roles
        mvc.perform(get("/api/events").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(eventId));
        mvc.perform(get("/api/announcements").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(noticeId));

        // 5. Student QR tokens
        MvcResult qrRes = mvc.perform(get("/api/student/qr").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qrToken").isNotEmpty())
                .andExpect(jsonPath("$.imageBase64").isNotEmpty())
                .andReturn();
        String rahulQr = json.readTree(qrRes.getResponse().getContentAsString()).get("qrToken").asText();

        MvcResult priyaQrRes = mvc.perform(get("/api/student/qr").header("Authorization", "Bearer " + priyaToken))
                .andExpect(status().isOk())
                .andReturn();
        String priyaQr = json.readTree(priyaQrRes.getResponse().getContentAsString()).get("qrToken").asText();

        // 6. Teacher attendance workflow: roster, start session, QR scan, duplicate check, close
        mvc.perform(get("/api/teacher/students")
                        .param("department", "Computer Science")
                        .param("year", "2")
                        .param("section", "A")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].rollNumber").value("CS2026-01"));

        MvcResult sessionRes = mvc.perform(post("/api/teacher/sessions")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department": "Computer Science",
                                  "year": 2,
                                  "section": "A",
                                  "subject": "Data Structures"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        long sessionId = json.readTree(sessionRes.getResponse().getContentAsString()).get("id").asLong();

        // Valid scan
        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/scan")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("qrToken", rahulQr))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("CS2026-01"));

        // Duplicate scan rejected with 409
        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/scan")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("qrToken", rahulQr))))
                .andExpect(status().isConflict());

        // Student from another section rejected with 400
        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/scan")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("qrToken", priyaQr))))
                .andExpect(status().isBadRequest());

        // Unknown QR rejected with 404
        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/scan")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"qrToken\":\"nonexistent-token\"}"))
                .andExpect(status().isNotFound());

        // Close session and verify scan on closed session fails with 400
        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/close")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mvc.perform(post("/api/teacher/sessions/" + sessionId + "/scan")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("qrToken", rahulQr))))
                .andExpect(status().isBadRequest());

        // 7. Student attendance history & percentage summary
        mvc.perform(get("/api/student/attendance").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].subject").value("Data Structures"));

        mvc.perform(get("/api/student/attendance/summary").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalHeld").value(1))
                .andExpect(jsonPath("$.totalAttended").value(1))
                .andExpect(jsonPath("$.percentage").value(100.0));

        // 8. Admin views attendance sessions & records, updates & deletes student
        MvcResult adminStudentsRes = mvc.perform(get("/api/admin/students")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn();
        JsonNode studentsArr = json.readTree(adminStudentsRes.getResponse().getContentAsString());
        long rahulId = studentsArr.get(0).get("id").asLong();

        mvc.perform(get("/api/admin/attendance/sessions").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].presentCount").value(1));

        mvc.perform(get("/api/admin/attendance/sessions/" + sessionId + "/records")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(put("/api/admin/students/" + rahulId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Rahul Verma Updated",
                                  "rollNumber": "CS2026-01",
                                  "department": "Computer Science",
                                  "year": 2,
                                  "section": "A",
                                  "phone": "9000000000"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rahul Verma Updated"));

        mvc.perform(delete("/api/admin/students/" + rahulId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Cleanup event & announcement
        mvc.perform(delete("/api/admin/events/" + eventId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/announcements/" + noticeId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }
}
