package com.zzl.geo.platform.service;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于本地内存的邮箱验证码服务（与 service-sooboo 同方案）：6 位数字，5 分钟有效，60 秒内不可重发。
 * 单机存 {@link ConcurrentHashMap}，读时判过期；多实例部署需替换为 Redis 等共享存储。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailCodeService {

    /** 验证码有效期：5 分钟 */
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;
    /** 发送频率限制：60 秒内不可重复发送 */
    private static final long RESEND_INTERVAL_MILLIS = 60 * 1000L;
    private static final Random RANDOM = new Random();

    private final EmailCodeMailer mailer;

    private final ConcurrentHashMap<String, CodeEntry> store = new ConcurrentHashMap<>();

    public void sendCode(String email) {
        long now = System.currentTimeMillis();
        CodeEntry existing = store.get(email);
        if (existing != null && now < existing.sendTime + RESEND_INTERVAL_MILLIS) {
            throw new BusinessException(CodeEnum.AUTH_EMAIL_CODE_SEND_FREQUENT);
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        store.put(email, new CodeEntry(code, now, now + EXPIRE_MILLIS));
        mailer.send(email, code);
    }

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
