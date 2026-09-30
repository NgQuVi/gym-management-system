package com.gymmanagement.api.auth.service.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "mail.delivery", havingValue = "smtp")
public class SmtpEmailService implements EmailService {
    private final JavaMailSender mailSender;
    private final String sender;

    public SmtpEmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String sender) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @Override
    public void sendTemporaryPassword(
            String email, String fullName, String phone, String temporaryPassword) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(sender);
            helper.setTo(email);
            helper.setSubject("Tài khoản hội viên PulseFit");
            helper.setText("""
                    Xin chào %s,

                    Hồ sơ hội viên PulseFit của bạn đã được tạo thành công.
                    Số điện thoại đăng nhập: %s
                    Mật khẩu tạm thời: %s

                    Vui lòng đăng nhập và đổi mật khẩu ngay trong lần sử dụng đầu tiên.
                    """.formatted(fullName, phone, temporaryPassword), false);
            mailSender.send(message);
        } catch (MessagingException exception) {
            throw new IllegalStateException("Không thể gửi email mật khẩu khởi tạo.", exception);
        }
    }

    @Override
    public void sendTrainerTemporaryPassword(
            String email, String fullName, String phone, String temporaryPassword) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(sender);
            helper.setTo(email);
            helper.setSubject("Tài khoản huấn luyện viên PulseFit");
            helper.setText("""
                    Xin chào %s,

                    Tài khoản huấn luyện viên PulseFit của bạn đã được tạo thành công.
                    Số điện thoại đăng nhập: %s
                    Mật khẩu tạm thời: %s

                    Vui lòng đăng nhập và đổi mật khẩu ngay trong lần sử dụng đầu tiên.
                    """.formatted(fullName, phone, temporaryPassword), false);
            mailSender.send(message);
        } catch (MessagingException exception) {
            throw new IllegalStateException("Không thể gửi email mật khẩu khởi tạo.", exception);
        }
    }
}
