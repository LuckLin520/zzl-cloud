package com.zzl.geo.platform.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 验证码邮件投递器：独立 Bean 承载 {@code @Async}，避免自调用不走代理导致同步阻塞发信请求。
 * 发送失败仅记日志（验证码已在内存中，用户可稍后重发）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailCodeMailer {

    private final JavaMailSender mailSender;

    @Value("${spring.mail-sender}")
    private String mailFrom;

    @Async
    public void send(String email, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("【SooBoo GeoApi】邮箱验证码");
            helper.setText("您的验证码是：<b>" + code + "</b>，有效期 5 分钟。如非本人操作请忽略。", true);
            mailSender.send(message);
            log.info("[platform] 邮箱验证码已发送：email={}", email);
        } catch (MessagingException e) {
            log.error("[platform] 邮箱验证码发送失败：email={}, err={}", email, e.getMessage());
        }
    }
}
