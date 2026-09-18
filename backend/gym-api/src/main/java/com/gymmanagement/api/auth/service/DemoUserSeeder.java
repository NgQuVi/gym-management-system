package com.gymmanagement.api.auth.service;

import com.gymmanagement.api.auth.domain.AppUser;
import com.gymmanagement.api.auth.domain.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.auth.service.email.EmailService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"local", "dev"})
@ConditionalOnProperty(name = "auth.demo-seed.enabled", havingValue = "true")
public class DemoUserSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);
    private static final String TEMPORARY_PASSWORD = "Temp@12345";

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public DemoUserSeeder(AppUserRepository userRepository, PasswordEncoder passwordEncoder, EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<DemoAccount> accounts = List.of(
                new DemoAccount("0900000001", "member.demo@gym.local", UserRole.MEMBER),
                new DemoAccount("0900000002", "trainer.demo@gym.local", UserRole.TRAINER),
                new DemoAccount("0900000003", "receptionist.demo@gym.local", UserRole.RECEPTIONIST),
                new DemoAccount("0900000004", "admin.demo@gym.local", UserRole.ADMIN));

        accounts.forEach(this::createIfMissing);
        log.info("Demo auth accounts ready: {}", accounts.stream()
                .map(account -> account.role() + "=" + account.phone()).toList());
    }

    private void createIfMissing(DemoAccount account) {
        if (userRepository.findByPhone(account.phone()).isPresent()) {
            return;
        }
        AppUser user = new AppUser(account.phone(), account.email(),
                passwordEncoder.encode(TEMPORARY_PASSWORD), account.role(), true);
        userRepository.save(user);
        emailService.sendTemporaryPassword(account.email(), TEMPORARY_PASSWORD);
    }

    private record DemoAccount(String phone, String email, UserRole role) {
    }
}
