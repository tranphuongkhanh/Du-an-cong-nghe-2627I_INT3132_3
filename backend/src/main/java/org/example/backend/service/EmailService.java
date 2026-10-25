package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.config.AppProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final AppProperties appProperties;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Async
    public void sendVerificationEmail(String toEmail, String fullName, String rawToken) {
        String verificationUrl = appProperties.getFrontendUrl() + "/verify-email?token=" + rawToken;
        String subject = "Xác nhận đăng ký tài khoản";
        String content = String.format(
                "Xin chào %s,\n\n" +
                        "Cảm ơn bạn đã đăng ký tài khoản. Vui lòng bấm vào liên kết dưới đây để kích hoạt tài khoản của bạn:\n"
                        +
                        "%s\n\n" +
                        "Liên kết này có hiệu lực trong vòng 24 giờ.\n\n",
                fullName, verificationUrl);

        sendEmail(toEmail, subject, content);
    }

    @Async
    public void sendPasswordResetEmail(String toEmail, String fullName, String rawToken) {
        String resetUrl = appProperties.getFrontendUrl() + "/reset-password?token=" + rawToken;
        String subject = "Yêu cầu đặt lại mật khẩu";
        String content = String.format(
                "Xin chào %s,\n\n" +
                        "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.\n" +
                        "Vui lòng bấm vào liên kết dưới đây để đặt mật khẩu mới:\n" +
                        "%s\n\n" +
                        "Liên kết này có hiệu lực trong vòng 1 giờ. Nếu bạn không yêu cầu điều này, xin vui lòng bỏ qua email.\n\n",
                fullName, resetUrl);

        sendEmail(toEmail, subject, content);
    }

    private void sendEmail(String toEmail, String subject, String text) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.info("[MOCK EMAIL - SMTP CHƯA CẤU HÌNH]\nTo: {}\nSubject: {}\nContent:\n{}",
                    toEmail, subject, text);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("Đã gửi email thành công tới {}", toEmail);
        } catch (Exception e) {
            log.warn("Không thể gửi email qua SMTP: {}. Nội dung email:\nTo: {}\nSubject: {}\nContent:\n{}",
                    e.getMessage(), toEmail, subject, text);
        }
    }
}
