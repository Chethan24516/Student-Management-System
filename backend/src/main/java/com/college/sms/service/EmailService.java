package com.college.sms.service;

import com.college.sms.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public EmailService(JavaMailSender mailSender, @Value("${app.mail.enabled}") boolean enabled,
                        @Value("${app.mail.from}") String from,
                        @Value("${spring.mail.username:}") String username,
                        @Value("${spring.mail.password:}") String password) {
        if (enabled && (!StringUtils.hasText(from) || !StringUtils.hasText(username) || !StringUtils.hasText(password))) {
            throw new IllegalStateException(
                    "Mail is enabled but MAIL_USERNAME, MAIL_PASSWORD, or MAIL_FROM is missing.");
        }
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    public void send(String to, String subject, String body) {
        if (!enabled) {
            log.warn("MAIL DISABLED - would send to {}: {} | {}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(body);
            mailSender.send(m);
        } catch (MailException e) {
            log.error("Email failed", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not send the OTP email. Check the mail settings.");
        }
    }
}
