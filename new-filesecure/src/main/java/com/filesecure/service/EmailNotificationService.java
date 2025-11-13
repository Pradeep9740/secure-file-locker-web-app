package com.filesecure.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.from:no-reply@filesecure.local}")
    private String fromAddress;

    public void send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            logger.warn("Email 'to' address is empty; skipping send. Subject: {}", subject);
            return;
        }

        // If JavaMailSender is not configured or mail host missing, fallback to stub logging
        boolean mailConfigured = mailSender != null && mailHost != null && !mailHost.isBlank();
        if (!mailConfigured) {
            logger.info("[Email stub] To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            logger.debug("Email dispatched to {} with subject '{}'.", to, subject);
        } catch (Exception ex) {
            // Don’t throw — avoid breaking request flows; log and fallback
            logger.error("Failed to send email to {} with subject '{}': {}", to, subject, ex.getMessage(), ex);
            logger.info("[Email fallback] To: {} | Subject: {}\n{}", to, subject, body);
        }
    }
}