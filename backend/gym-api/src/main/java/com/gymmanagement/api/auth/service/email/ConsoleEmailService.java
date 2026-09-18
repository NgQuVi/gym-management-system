package com.gymmanagement.api.auth.service.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile({"local", "dev"})
public class ConsoleEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailService.class);

    @Override
    public void sendTemporaryPassword(String email, String temporaryPassword) {
        log.info("[MOCK EMAIL] Temporary password for {}: {}", email, temporaryPassword);
    }
}
