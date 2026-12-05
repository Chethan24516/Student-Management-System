package com.college.sms.controller;

import com.college.sms.dto.Dtos.*;
import com.college.sms.model.*;
import com.college.sms.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Everything under /api/admin requires the ADMIN role (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final PeopleService people;
    private final AttendanceService attendance;
    private final ContentService content;

    public AdminController(PeopleService people, AttendanceService attendance, ContentService content) {
        this.people = people;
        this.attendance = attendance;
        this.content = content;
    }

    // students: view, update, delete
    @GetMapping("/students") public List<StudentView> students() { return people.allStudents(); }
    @PutMapping("/students/{id}") public StudentView updateStudent(@PathVariable Long id, @Valid @RequestBody StudentUpdateRequest r) { return people.updateStudent(id, r); }
    @DeleteMapping("/students/{id}") public ResponseEntity<Void> deleteStudent(@PathVariable Long id) { people.deleteStudent(id); return ResponseEntity.noContent().build(); }

    // teachers: add, view, update, delete
    @GetMapping("/teachers") public List<TeacherView> teachers() { return people.allTeachers(); }
    @PostMapping("/teachers") public TeacherView addTeacher(@Valid @RequestBody TeacherRequest r) { return people.addTeacher(r); }
    @PutMapping("/teachers/{id}") public TeacherView updateTeacher(@PathVariable Long id, @Valid @RequestBody TeacherRequest r) { return people.updateTeacher(id, r); }
    @DeleteMapping("/teachers/{id}") public ResponseEntity<Void> deleteTeacher(@PathVariable Long id) { people.deleteTeacher(id); return ResponseEntity.noContent().build(); }

    // classroom attendance (view only)
    @GetMapping("/attendance/sessions") public List<SessionView> sessions() { return attendance.allSessions(); }
    @GetMapping("/attendance/sessions/{id}/records") public List<AttendanceRecordView> records(@PathVariable Long id) { return attendance.records(null, id); }

    // events: add, update, delete (viewing is GET /api/events)
    @PostMapping("/events") public Event addEvent(@Valid @RequestBody EventRequest r) { return content.addEvent(r); }
    @PutMapping("/events/{id}") public Event updateEvent(@PathVariable Long id, @Valid @RequestBody EventRequest r) { return content.updateEvent(id, r); }
    @DeleteMapping("/events/{id}") public ResponseEntity<Void> deleteEvent(@PathVariable Long id) { content.deleteEvent(id); return ResponseEntity.noContent().build(); }

    // announcements: add, update, delete (viewing is GET /api/announcements)
    @PostMapping("/announcements") public Announcement addAnnouncement(@Valid @RequestBody AnnouncementRequest r) { return content.addAnnouncement(r); }
    @PutMapping("/announcements/{id}") public Announcement updateAnnouncement(@PathVariable Long id, @Valid @RequestBody AnnouncementRequest r) { return content.updateAnnouncement(id, r); }
    @DeleteMapping("/announcements/{id}") public ResponseEntity<Void> deleteAnnouncement(@PathVariable Long id) { content.deleteAnnouncement(id); return ResponseEntity.noContent().build(); }
}
