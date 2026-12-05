package com.college.sms.repository;

import com.college.sms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    boolean existsBySessionIdAndStudentId(Long sessionId, Long studentId);
    long countBySessionId(Long sessionId);
    List<Attendance> findBySessionIdOrderByMarkedAtAsc(Long sessionId);
    List<Attendance> findByStudentIdOrderByMarkedAtDesc(Long studentId);
    void deleteByStudentId(Long studentId);

    @Query("select a.session.subject, count(a) from Attendance a where a.student.id = :sid group by a.session.subject")
    List<Object[]> countAttendedBySubject(@Param("sid") Long studentId);
}
