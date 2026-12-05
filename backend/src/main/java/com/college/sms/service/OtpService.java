package com.college.sms.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.college.sms.exception.ApiException;
import com.college.sms.model.EmailOtp;
import com.college.sms.repository.EmailOtpRepository;

@Service
public class OtpService {
    public static final int EXPIRY_MINUTES = 5;
    public static final int MAX_ATTEMPTS = 5;

    private final EmailOtpRepository repo;
    private final PasswordEncoder encoder;
    private final EmailService email;
    private final SecureRandom random = new SecureRandom();

    public OtpService(EmailOtpRepository repo, PasswordEncoder encoder, EmailService email) {
        this.repo = repo;
        this.encoder = encoder;
        this.email = email;
    }

    /** Creates a fresh six-digit OTP (invalidating older ones) and emails it. */
    @Transactional
    public void generateAndSend(String to) {
        repo.findByEmailAndUsedFalse(to).forEach(o -> { o.setUsed(true); repo.save(o); });
        String code = String.format("%06d", random.nextInt(1_000_000));
        EmailOtp otp = new EmailOtp();
        otp.setEmail(to);
        otp.setOtpHash(encoder.encode(code));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(EXPIRY_MINUTES));
        repo.save(otp);
        email.send(to, "Your College SMS verification code",
                // "Your verification code is " + code + ". It expires in " + EXPIRY_MINUTES + " minutes."
            
            
            
            "Ayya / Amma,\n\n" +
            "Namaskaram🙏.\n\n" +
            "Mee Mail ki OTP Vachindi Kaasta Chebutaaraa ...\n\n" +
            "Mee OTP : " + code + "\n\n" +
            "This OTP expires in " + EXPIRY_MINUTES + " minutes.\n\n" +
            "Do not share this OTP with anyone."
        
        );
    }

    

    /** noRollbackFor keeps the incremented attempt counter even though we throw. */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(String to, String code) {
        EmailOtp otp = repo.findTopByEmailAndUsedFalseOrderByIdDesc(to)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active code. Request a new OTP."));
        if (otp.getExpiresAt().isBefore(LocalDateTime.now()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "This code has expired. Request a new OTP.");
        if (otp.getAttempts() >= MAX_ATTEMPTS)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Request a new OTP.");
        if (!encoder.matches(code, otp.getOtpHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            repo.save(otp);
            int left = MAX_ATTEMPTS - otp.getAttempts();
            throw new ApiException(HttpStatus.BAD_REQUEST, left > 0
                    ? "Incorrect code. " + left + " attempt(s) left."
                    : "Too many incorrect attempts. Request a new OTP.");
        }
        otp.setUsed(true);
        repo.save(otp);
    }
}
