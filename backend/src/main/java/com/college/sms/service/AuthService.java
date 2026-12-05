package com.college.sms.service;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.*;
import com.college.sms.repository.*;
import com.college.sms.security.JwtUtil;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final PasswordEncoder encoder;
    private final OtpService otp;
    private final JwtUtil jwt;

    public AuthService(UserRepository users, StudentRepository students, TeacherRepository teachers,
                       PasswordEncoder encoder, OtpService otp, JwtUtil jwt) {
        this.users = users;
        this.students = students;
        this.teachers = teachers;
        this.encoder = encoder;
        this.otp = otp;
        this.jwt = jwt;
    }

    @Transactional
    public MessageResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        String roll = r.rollNumber().trim();
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "This email is already registered.");
        if (students.existsByRollNumber(roll)) throw new ApiException(HttpStatus.CONFLICT, "This roll number is already registered.");

        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.STUDENT);
        u.setEnabled(false); // activated after OTP verification

        Student s = new Student();
        s.setUser(u);
        s.setFullName(r.fullName().trim());
        s.setRollNumber(roll);
        s.setDepartment(r.department().trim());
        s.setStudyYear(r.year());
        s.setSection(r.section().trim().toUpperCase());
        s.setPhone(r.phone());
        s.setQrToken(UUID.randomUUID().toString());
        students.save(s);

        otp.generateAndSend(email);
        return new MessageResponse("Registered. A 6-digit code was sent to " + email + ".");
    }

    @Transactional(noRollbackFor = ApiException.class)
    public MessageResponse verifyOtp(VerifyOtpRequest r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found for this email."));
        if (u.isEnabled()) return new MessageResponse("Account already verified. You can log in.");
        otp.verify(email, r.otp());
        u.setEnabled(true);
        users.save(u);
        return new MessageResponse("Email verified. Your account is active.");
    }

    @Transactional
    public MessageResponse resendOtp(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        User u = users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found for this email."));
        if (u.isEnabled()) throw new ApiException(HttpStatus.BAD_REQUEST, "Account is already verified.");
        otp.generateAndSend(email);
        return new MessageResponse("A new code was sent to " + email + ".");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email)
                .filter(x -> encoder.matches(r.password(), x.getPassword()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!u.isEnabled())
            throw new ApiException(HttpStatus.FORBIDDEN, "Account not verified. Enter the OTP sent to your email.");
        String name = switch (u.getRole()) {
            case STUDENT -> students.findByUserEmail(email).map(Student::getFullName).orElse(email);
            case TEACHER -> teachers.findByUserEmail(email).map(Teacher::getFullName).orElse(email);
            case ADMIN -> "Administrator";
        };
        return new AuthResponse(jwt.generate(email, u.getRole().name()), u.getRole().name(), email, name);
    }
}
