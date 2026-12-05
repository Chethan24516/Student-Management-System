package com.college.sms.service;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.*;
import com.college.sms.repository.*;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Student and teacher management (admin) plus the roster lookup used by teachers. */
@Service
public class PeopleService {
    private final StudentRepository students;
    private final StudentProfilePhotoRepository photos;
    private final TeacherRepository teachers;
    private final TeacherProfilePhotoRepository teacherPhotos;
    private final UserRepository users;
    private final AttendanceRepository attendance;
    private final AttendanceSessionRepository sessions;
    private final PasswordEncoder encoder;

    public PeopleService(StudentRepository students, StudentProfilePhotoRepository photos,
                         TeacherRepository teachers, TeacherProfilePhotoRepository teacherPhotos, UserRepository users,
                         AttendanceRepository attendance, AttendanceSessionRepository sessions, PasswordEncoder encoder) {
        this.students = students;
        this.photos = photos;
        this.teachers = teachers;
        this.teacherPhotos = teacherPhotos;
        this.users = users;
        this.attendance = attendance;
        this.sessions = sessions;
        this.encoder = encoder;
    }

    public static StudentView view(Student s) {
        return new StudentView(s.getId(), s.getFullName(), s.getUser().getEmail(), s.getRollNumber(),
                s.getDepartment(), s.getStudyYear(), s.getSection(), s.getPhone());
    }

    public static TeacherView view(Teacher t) {
        return new TeacherView(t.getId(), t.getFullName(), t.getUser().getEmail(), t.getEmployeeId(),
                t.getDepartment(), t.getPhone());
    }

    // ---------------- students ----------------
    @Transactional(readOnly = true)
    public List<StudentView> allStudents() {
        return students.findAll().stream().map(PeopleService::view)
                .sorted(Comparator.comparing(StudentView::rollNumber)).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentView> roster(String department, Integer year, String section) {
        return students.findByDepartmentIgnoreCaseAndStudyYearAndSectionIgnoreCase(department.trim(), year, section.trim())
                .stream().map(PeopleService::view).sorted(Comparator.comparing(StudentView::rollNumber)).toList();
    }

    @Transactional
    public StudentView updateStudent(Long id, StudentUpdateRequest r) {
        Student s = students.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found."));
        if (students.existsByRollNumberAndIdNot(r.rollNumber().trim(), id))
            throw new ApiException(HttpStatus.CONFLICT, "Roll number already used by another student.");
        s.setFullName(r.fullName().trim());
        s.setRollNumber(r.rollNumber().trim());
        s.setDepartment(r.department().trim());
        s.setStudyYear(r.year());
        s.setSection(r.section().trim().toUpperCase());
        s.setPhone(r.phone());
        return view(students.save(s));
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student s = students.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found."));
        attendance.deleteByStudentId(id);
        photos.deleteById(id);
        students.delete(s); // cascades to the login user
    }

    // ---------------- teachers ----------------
    @Transactional(readOnly = true)
    public List<TeacherView> allTeachers() {
        return teachers.findAll().stream().map(PeopleService::view)
                .sorted(Comparator.comparing(TeacherView::fullName)).toList();
    }

    @Transactional
    public TeacherView addTeacher(TeacherRequest r) {
        String email = r.email().trim().toLowerCase();
        if (r.password() == null || r.password().length() < 8)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters.");
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Email already in use.");
        if (teachers.existsByEmployeeId(r.employeeId().trim())) throw new ApiException(HttpStatus.CONFLICT, "Employee ID already in use.");
        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.TEACHER);
        u.setEnabled(true);
        Teacher t = new Teacher();
        t.setUser(u);
        apply(t, r);
        return view(teachers.save(t));
    }

    @Transactional
    public TeacherView updateTeacher(Long id, TeacherRequest r) {
        Teacher t = teachers.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found."));
        String email = r.email().trim().toLowerCase();
        if (!email.equals(t.getUser().getEmail()) && users.existsByEmail(email))
            throw new ApiException(HttpStatus.CONFLICT, "Email already in use.");
        if (teachers.existsByEmployeeIdAndIdNot(r.employeeId().trim(), id))
            throw new ApiException(HttpStatus.CONFLICT, "Employee ID already in use.");
        t.getUser().setEmail(email);
        if (r.password() != null && !r.password().isBlank()) {
            if (r.password().length() < 8) throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters.");
            t.getUser().setPassword(encoder.encode(r.password()));
        }
        apply(t, r);
        return view(teachers.save(t));
    }

    @Transactional
    public void deleteTeacher(Long id) {
        Teacher t = teachers.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found."));
        if (sessions.existsByTeacherId(id))
            throw new ApiException(HttpStatus.CONFLICT, "This teacher has attendance sessions on record and cannot be deleted.");
        teacherPhotos.deleteById(id);
        teachers.delete(t);
    }

    private void apply(Teacher t, TeacherRequest r) {
        t.setFullName(r.fullName().trim());
        t.setEmployeeId(r.employeeId().trim());
        t.setDepartment(r.department().trim());
        t.setPhone(r.phone());
    }
}
