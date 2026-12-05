package com.college.sms.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** All request/response objects in one place. */
public final class Dtos {
    private Dtos() {}

    // ---------- auth ----------
    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password,
            @NotBlank String rollNumber,
            @NotBlank String department,
            @NotNull @Min(1) @Max(6) Integer year,
            @NotBlank String section,
            String phone) {}

    public record VerifyOtpRequest(@NotBlank @Email String email, @NotBlank @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String otp) {}
    public record EmailRequest(@NotBlank @Email String email) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record AuthResponse(String token, String role, String email, String name) {}
    public record MessageResponse(String message) {}

    // ---------- people ----------
    public record StudentUpdateRequest(
            @NotBlank String fullName,
            @NotBlank String rollNumber,
            @NotBlank String department,
            @NotNull @Min(1) @Max(6) Integer year,
            @NotBlank String section,
            String phone) {}

    public record StudentView(Long id, String fullName, String email, String rollNumber, String department,
                              Integer year, String section, String phone) {}

    /** password is required when creating a teacher and optional when updating. */
    public record TeacherRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            String password,
            @NotBlank String employeeId,
            @NotBlank String department,
            String phone) {}

    public record TeacherView(Long id, String fullName, String email, String employeeId, String department, String phone) {}

    // ---------- content ----------
    public record EventRequest(@NotBlank String title, String description, @NotNull LocalDate eventDate, String venue) {}
    public record AnnouncementRequest(@NotBlank String title, @NotBlank String message) {}

    // ---------- attendance ----------
    public record SessionStartRequest(@NotBlank String department, @NotNull @Min(1) @Max(6) Integer year,
                                      @NotBlank String section, @NotBlank String subject) {}
    public record ScanRequest(@NotBlank String qrToken) {}
    public record ScanResponse(String message, String studentName, String rollNumber) {}

    public record SessionView(Long id, String teacherName, String department, Integer year, String section,
                              String subject, LocalDateTime startedAt, LocalDateTime closedAt, String status,
                              long presentCount, long totalStudents) {}

    public record AttendanceRecordView(Long id, Long studentId, String studentName, String rollNumber, LocalDateTime markedAt) {}
    public record StudentAttendanceView(Long sessionId, String subject, String teacherName, LocalDateTime markedAt) {}

    public record SubjectSummary(String subject, long held, long attended, double percentage) {}
    public record AttendanceSummary(long totalHeld, long totalAttended, double percentage, List<SubjectSummary> subjects) {}

    public record QrView(String qrToken, String imageBase64) {}
}
