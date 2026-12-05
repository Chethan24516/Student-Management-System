package com.college.sms.controller;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.Teacher;
import com.college.sms.model.TeacherProfilePhoto;
import com.college.sms.repository.TeacherProfilePhotoRepository;
import com.college.sms.repository.TeacherRepository;
import com.college.sms.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

/** Everything under /api/teacher requires the TEACHER role. */
@RestController
@RequestMapping("/api/teacher")
public class TeacherController {
    private final PeopleService people;
    private final AttendanceService attendance;
    private final TeacherRepository teachers;
    private final TeacherProfilePhotoRepository photos;
    private final ProfilePhotoValidator photoValidator;

    public TeacherController(PeopleService people, AttendanceService attendance, TeacherRepository teachers,
                             TeacherProfilePhotoRepository photos, ProfilePhotoValidator photoValidator) {
        this.people = people;
        this.attendance = attendance;
        this.teachers = teachers;
        this.photos = photos;
        this.photoValidator = photoValidator;
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public TeacherView profile(Authentication auth) {
        return teachers.findByUserEmail(auth.getName()).map(PeopleService::view)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher profile not found."));
    }

    @PutMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<Void> uploadProfilePhoto(Authentication auth, @RequestParam("file") MultipartFile file) {
        Teacher teacher = findTeacher(auth);
        ProfilePhotoValidator.PhotoData photoData = photoValidator.validate(file);
        TeacherProfilePhoto photo = photos.findById(teacher.getId()).orElseGet(TeacherProfilePhoto::new);
        photo.setTeacher(teacher);
        photo.setImageData(photoData.bytes());
        photo.setContentType(photoData.contentType());
        photos.save(photo);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profile/photo")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> profilePhoto(Authentication auth) {
        Teacher teacher = findTeacher(auth);
        TeacherProfilePhoto photo = photos.findById(teacher.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile photo not found."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getImageData());
    }

    @GetMapping("/students")
    public List<StudentView> students(@RequestParam String department, @RequestParam Integer year, @RequestParam String section) {
        return people.roster(department, year, section);
    }

    @PostMapping("/sessions")
    public SessionView start(Authentication auth, @Valid @RequestBody SessionStartRequest r) { return attendance.start(auth.getName(), r); }

    @GetMapping("/sessions/active")
    public ResponseEntity<SessionView> active(Authentication auth) {
        return attendance.active(auth.getName()).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/sessions")
    public List<SessionView> sessions(Authentication auth) { return attendance.teacherSessions(auth.getName()); }

    @PostMapping("/sessions/{id}/scan")
    public ScanResponse scan(Authentication auth, @PathVariable Long id, @Valid @RequestBody ScanRequest r) {
        return attendance.scan(auth.getName(), id, r.qrToken());
    }

    @GetMapping("/sessions/{id}/records")
    public List<AttendanceRecordView> records(Authentication auth, @PathVariable Long id) { return attendance.records(auth.getName(), id); }

    @PostMapping("/sessions/{id}/close")
    public SessionView close(Authentication auth, @PathVariable Long id) { return attendance.close(auth.getName(), id); }

    private Teacher findTeacher(Authentication auth) {
        return teachers.findByUserEmail(auth.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher profile not found."));
    }
}
