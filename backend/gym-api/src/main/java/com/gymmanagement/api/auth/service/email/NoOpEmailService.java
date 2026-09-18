package com.gymmanagement.api.auth.service.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local & !dev")
public class NoOpEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(NoOpEmailService.class);

    @Override
    public void sendTemporaryPassword(String email, String temporaryPassword) {
        log.warn("SMTP is not configured; temporary-password email to {} was not sent", email);
    }
}
