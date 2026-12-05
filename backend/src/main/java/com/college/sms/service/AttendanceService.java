package com.college.sms.service;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.*;
import com.college.sms.repository.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Classroom attendance: sessions, QR scanning, history and percentages. (Not used for college events.) */
@Service
public class AttendanceService {
    private final AttendanceSessionRepository sessions;
    private final AttendanceRepository attendance;
    private final StudentRepository students;
    private final TeacherRepository teachers;

    public AttendanceService(AttendanceSessionRepository sessions, AttendanceRepository attendance,
                             StudentRepository students, TeacherRepository teachers) {
        this.sessions = sessions;
        this.attendance = attendance;
        this.students = students;
        this.teachers = teachers;
    }

    // ---------------- teacher: session lifecycle ----------------
    @Transactional
    public SessionView start(String teacherEmail, SessionStartRequest r) {
        Teacher t = teacher(teacherEmail);
        if (sessions.findFirstByTeacherIdAndStatus(t.getId(), SessionStatus.ACTIVE).isPresent())
            throw new ApiException(HttpStatus.CONFLICT, "You already have an active session. Close it before starting another.");
        AttendanceSession s = new AttendanceSession();
        s.setTeacher(t);
        s.setDepartment(r.department().trim());
        s.setStudyYear(r.year());
        s.setSection(r.section().trim().toUpperCase());
        s.setSubject(r.subject().trim());
        return view(sessions.save(s));
    }

    @Transactional(readOnly = true)
    public Optional<SessionView> active(String teacherEmail) {
        return sessions.findFirstByTeacherIdAndStatus(teacher(teacherEmail).getId(), SessionStatus.ACTIVE).map(this::view);
    }

    @Transactional
    public SessionView close(String teacherEmail, Long sessionId) {
        AttendanceSession s = ownedSession(teacherEmail, sessionId);
        if (s.getStatus() == SessionStatus.CLOSED) throw new ApiException(HttpStatus.BAD_REQUEST, "Session is already closed.");
        s.setStatus(SessionStatus.CLOSED);
        s.setClosedAt(LocalDateTime.now());
        return view(sessions.save(s));
    }

    /** Validates the scanned student and the session, rejects duplicates, then stores the attendance. */
    @Transactional
    public ScanResponse scan(String teacherEmail, Long sessionId, String qrToken) {
        AttendanceSession s = ownedSession(teacherEmail, sessionId);
        if (s.getStatus() != SessionStatus.ACTIVE) throw new ApiException(HttpStatus.BAD_REQUEST, "This session is closed.");
        Student st = students.findByQrToken(qrToken.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invalid QR code."));
        boolean sameClass = st.getDepartment().equalsIgnoreCase(s.getDepartment())
                && st.getStudyYear().equals(s.getStudyYear())
                && st.getSection().equalsIgnoreCase(s.getSection());
        if (!sameClass)
            throw new ApiException(HttpStatus.BAD_REQUEST, st.getFullName() + " is not in " + s.getDepartment()
                    + " year " + s.getStudyYear() + " section " + s.getSection() + ".");
        if (attendance.existsBySessionIdAndStudentId(sessionId, st.getId()))
            throw new ApiException(HttpStatus.CONFLICT, st.getFullName() + " is already marked present.");
        Attendance a = new Attendance();
        a.setSession(s);
        a.setStudent(st);
        try {
            attendance.saveAndFlush(a);
        } catch (DataIntegrityViolationException e) { // two scans racing each other
            throw new ApiException(HttpStatus.CONFLICT, st.getFullName() + " is already marked present.");
        }
        return new ScanResponse("Marked present", st.getFullName(), st.getRollNumber());
    }

    // ---------------- listing ----------------
    @Transactional(readOnly = true)
    public List<SessionView> teacherSessions(String teacherEmail) {
        return sessions.findByTeacherIdOrderByStartedAtDesc(teacher(teacherEmail).getId()).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<SessionView> allSessions() {
        return sessions.findAllByOrderByStartedAtDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordView> records(String teacherEmailOrNull, Long sessionId) {
        AttendanceSession s = teacherEmailOrNull == null
                ? sessions.findById(sessionId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found."))
                : ownedSession(teacherEmailOrNull, sessionId);
        return attendance.findBySessionIdOrderByMarkedAtAsc(s.getId()).stream()
                .map(a -> new AttendanceRecordView(a.getId(), a.getStudent().getId(), a.getStudent().getFullName(),
                        a.getStudent().getRollNumber(), a.getMarkedAt())).toList();
    }

    // ---------------- student ----------------
    @Transactional(readOnly = true)
    public List<StudentAttendanceView> history(String studentEmail) {
        Student st = student(studentEmail);
        return attendance.findByStudentIdOrderByMarkedAtDesc(st.getId()).stream()
                .map(a -> new StudentAttendanceView(a.getSession().getId(), a.getSession().getSubject(),
                        a.getSession().getTeacher().getFullName(), a.getMarkedAt())).toList();
    }

    /** Percentage = classes attended / classes held for the student's own department, year and section. */
    @Transactional(readOnly = true)
    public AttendanceSummary summary(String studentEmail) {
        Student st = student(studentEmail);
        Map<String, Long> held = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Object[] row : sessions.countHeldBySubject(st.getDepartment(), st.getStudyYear(), st.getSection()))
            held.put((String) row[0], (Long) row[1]);
        Map<String, Long> attended = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Object[] row : attendance.countAttendedBySubject(st.getId()))
            attended.put((String) row[0], (Long) row[1]);

        List<SubjectSummary> subjects = new ArrayList<>();
        long totalHeld = 0, totalAttended = 0;
        for (var e : held.entrySet()) {
            long att = Math.min(attended.getOrDefault(e.getKey(), 0L), e.getValue());
            subjects.add(new SubjectSummary(e.getKey(), e.getValue(), att, pct(att, e.getValue())));
            totalHeld += e.getValue();
            totalAttended += att;
        }
        return new AttendanceSummary(totalHeld, totalAttended, pct(totalAttended, totalHeld), subjects);
    }

    // ---------------- helpers ----------------
    private double pct(long a, long h) { return h == 0 ? 0 : Math.round(a * 1000.0 / h) / 10.0; }

    private Teacher teacher(String email) {
        return teachers.findByUserEmail(email).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher profile not found."));
    }

    private Student student(String email) {
        return students.findByUserEmail(email).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student profile not found."));
    }

    private AttendanceSession ownedSession(String teacherEmail, Long id) {
        AttendanceSession s = sessions.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found."));
        if (!s.getTeacher().getUser().getEmail().equals(teacherEmail))
            throw new ApiException(HttpStatus.FORBIDDEN, "This session belongs to another teacher.");
        return s;
    }

    private SessionView view(AttendanceSession s) {
        return new SessionView(s.getId(), s.getTeacher().getFullName(), s.getDepartment(), s.getStudyYear(),
                s.getSection(), s.getSubject(), s.getStartedAt(), s.getClosedAt(), s.getStatus().name(),
                attendance.countBySessionId(s.getId()),
                students.countByDepartmentIgnoreCaseAndStudyYearAndSectionIgnoreCase(s.getDepartment(), s.getStudyYear(), s.getSection()));
    }
}
