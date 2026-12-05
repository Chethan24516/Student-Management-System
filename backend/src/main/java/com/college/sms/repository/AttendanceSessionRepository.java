package com.college.sms.repository;

import com.college.sms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    List<AttendanceSession> findAllByOrderByStartedAtDesc();
    List<AttendanceSession> findByTeacherIdOrderByStartedAtDesc(Long teacherId);
    Optional<AttendanceSession> findFirstByTeacherIdAndStatus(Long teacherId, SessionStatus status);
    boolean existsByTeacherId(Long teacherId);

    @Query("select s.subject, count(s) from AttendanceSession s where lower(s.department) = lower(:dept) and s.studyYear = :year and lower(s.section) = lower(:sec) group by s.subject")
    List<Object[]> countHeldBySubject(@Param("dept") String dept, @Param("year") Integer year, @Param("sec") String sec);
}
