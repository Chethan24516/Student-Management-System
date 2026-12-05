package com.college.sms.repository;

import com.college.sms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserEmail(String email);
    Optional<Student> findByQrToken(String qrToken);
    boolean existsByRollNumber(String rollNumber);
    boolean existsByRollNumberAndIdNot(String rollNumber, Long id);
    List<Student> findByDepartmentIgnoreCaseAndStudyYearAndSectionIgnoreCase(String department, Integer studyYear, String section);
    long countByDepartmentIgnoreCaseAndStudyYearAndSectionIgnoreCase(String department, Integer studyYear, String section);
}
