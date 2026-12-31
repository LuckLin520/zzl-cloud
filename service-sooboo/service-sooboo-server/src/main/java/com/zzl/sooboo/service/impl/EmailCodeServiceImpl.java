package com.zzl.sooboo.service.impl;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.sooboo.service.EmailCodeService;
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
 * 基于本地内存的邮箱验证码实现，使用 {@link JavaMailSender} 发送真实邮件。
 * <p>
 * 单机方案：用 {@link ConcurrentHashMap} 存储验证码与过期时间，过期按读时校验。
 * 多实例部署需替换为 Redis 等共享存储。
 *
 * @author Lucklin
 */
@Slf4j
@Service
public class EmailCodeServiceImpl implements EmailCodeService {

    /** 验证码有效期：5 分钟 */
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;
    /** 发送频率限制：60 秒内不可重复发送 */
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
        // 异步发送：邮件投递慢，不应阻塞发码请求；发送失败仅记日志，用户可重试
        sendEmailAsync(email, code);
    }

    @Async
    public void sendEmailAsync(String email, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("【Sooboo】邮箱验证码");
            helper.setText("您的验证码是：<b>" + code + "</b>，有效期 5 分钟。如非本人操作请忽略。", true);
            mailSender.send(message);
            log.info("邮箱验证码已发送：email={}", email);
        } catch (MessagingException e) {
            // 发送失败不影响已生成的验证码（本地内存中仍在），用户可稍后重试
            log.error("邮箱验证码发送失败：email={}, err={}", email, e.getMessage());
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
        // 验证通过后立即失效，防止复用
        store.remove(email);
    }

    private record CodeEntry(String code, long sendTime, long expireTime) {
    }
}
