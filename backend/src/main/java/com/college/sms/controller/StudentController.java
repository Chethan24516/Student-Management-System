package com.college.sms.controller;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.Student;
import com.college.sms.model.StudentProfilePhoto;
import com.college.sms.repository.StudentProfilePhotoRepository;
import com.college.sms.repository.StudentRepository;
import com.college.sms.service.*;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

/** Everything under /api/student requires the STUDENT role. */
@RestController
@RequestMapping("/api/student")
public class StudentController {
    private final StudentRepository students;
    private final StudentProfilePhotoRepository photos;
    private final AttendanceService attendance;
    private final QrService qr;
    private final ProfilePhotoValidator photoValidator;

    public StudentController(StudentRepository students, StudentProfilePhotoRepository photos,
                             AttendanceService attendance, QrService qr, ProfilePhotoValidator photoValidator) {
        this.students = students;
        this.photos = photos;
        this.attendance = attendance;
        this.qr = qr;
        this.photoValidator = photoValidator;
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public StudentView profile(Authentication auth) {
        return students.findByUserEmail(auth.getName()).map(PeopleService::view)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student profile not found."));
    }

    @PutMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<Void> uploadProfilePhoto(Authentication auth, @RequestParam("file") MultipartFile file) {
        Student student = findStudent(auth);
        ProfilePhotoValidator.PhotoData photoData = photoValidator.validate(file);
        StudentProfilePhoto photo = photos.findById(student.getId()).orElseGet(StudentProfilePhoto::new);
        photo.setStudent(student);
        photo.setImageData(photoData.bytes());
        photo.setContentType(photoData.contentType());
        photos.save(photo);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profile/photo")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> profilePhoto(Authentication auth) {
        Student student = findStudent(auth);
        StudentProfilePhoto photo = photos.findById(student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile photo not found."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getImageData());
    }

    @GetMapping("/qr")
    @Transactional(readOnly = true)
    public QrView qr(Authentication auth) {
        return students.findByUserEmail(auth.getName()).map(s -> qr.generate(s.getQrToken()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student profile not found."));
    }

    @GetMapping("/attendance")
    public List<StudentAttendanceView> history(Authentication auth) { return attendance.history(auth.getName()); }

    @GetMapping("/attendance/summary")
    public AttendanceSummary summary(Authentication auth) { return attendance.summary(auth.getName()); }

    private Student findStudent(Authentication auth) {
        return students.findByUserEmail(auth.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student profile not found."));
    }

}
