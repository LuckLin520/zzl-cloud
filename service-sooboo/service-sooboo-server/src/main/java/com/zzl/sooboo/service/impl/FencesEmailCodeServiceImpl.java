package com.zzl.sooboo.service.impl;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.sooboo.service.FencesEmailCodeService;
import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * fences_user 专用邮箱验证码实现，逻辑与 {@code EmailCodeServiceImpl} 一致，存储隔离。
 */
@Slf4j
@Service
public class FencesEmailCodeServiceImpl implements FencesEmailCodeService {

    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;
    private static final long RESEND_INTERVAL_MILLIS = 60 * 1000L;
    private static final Random RANDOM = new Random();

    private final ConcurrentHashMap<String, CodeEntry> store = new ConcurrentHashMap<>();

    @Resource
    private JavaMailSender mailSender;

    @Value("${spring.mail-sender}")
    private String mailFrom;

    @Override
    public void sendCode(String email) {
        long now = System.currentTimeMillis();
        CodeEntry existing = store.get(email);
        if (existing != null && now < existing.sendTime + RESEND_INTERVAL_MILLIS) {
            throw new BusinessException(CodeEnum.AUTH_EMAIL_CODE_SEND_FREQUENT);
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        store.put(email, new CodeEntry(code, now, now + EXPIRE_MILLIS));
        sendEmailAsync(email, code);
    }

    @Async
    public void sendEmailAsync(String email, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("【Fences】邮箱验证码");
            helper.setText("您的验证码是：<b>" + code + "</b>，有效期 5 分钟。如非本人操作请忽略。", true);
            mailSender.send(message);
            log.info("fences 邮箱验证码已发送：email={}", email);
        } catch (MessagingException e) {
            log.error("fences 邮箱验证码发送失败：email={}, err={}", email, e.getMessage());
        }
    }

    @Override
    public void verify(String email, String code) {
        CodeEntry entry = store.get(email);
        if (entry == null || System.currentTimeMillis() > entry.expireTime) {
            store.remove(email);
            throw new BusinessException(CodeEnum.AUTH_EMAIL_CODE_ERROR);
        }
        if (!entry.code.equals(code)) {
            throw new BusinessException(CodeEnum.AUTH_EMAIL_CODE_ERROR);
        }
        store.remove(email);
    }

    private record CodeEntry(String code, long sendTime, long expireTime) {
    }
}
