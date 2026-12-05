package com.college.sms.repository;

import com.college.sms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {
    List<EmailOtp> findByEmailAndUsedFalse(String email);
    Optional<EmailOtp> findTopByEmailAndUsedFalseOrderByIdDesc(String email);
}
