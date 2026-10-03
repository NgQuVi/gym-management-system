package com.gymmanagement.api.auth.service.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "mail.delivery", havingValue = "console", matchIfMissing = true)
public class ConsoleEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailService.class);

    @Override
    public void sendTemporaryPassword(String email, String fullName, String phone, String temporaryPassword) {
        log.info(
                "[MOCK EMAIL] Member account for {}: recipient={}, loginPhone={}, temporaryPassword={}",
                fullName,
                email,
                phone,
                temporaryPassword);
    }

    @Override
    public void sendTrainerTemporaryPassword(String email, String fullName, String phone, String temporaryPassword) {
        log.info(
                "[MOCK EMAIL] Trainer account for {}: recipient={}, loginPhone={}, temporaryPassword={}",
                fullName,
                email,
                phone,
                temporaryPassword);
    }
}
