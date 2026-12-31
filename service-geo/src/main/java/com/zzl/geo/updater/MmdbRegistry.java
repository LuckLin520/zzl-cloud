package com.zzl.geo.updater;

import com.maxmind.geoip2.DatabaseReader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * mmdb 读取器注册表：持有当前生效的 City/ASN DatabaseReader，支持在线原子换库。
 * <p>
 * 优雅更新原理：新库文件完整加载并校验后才替换引用，替换后旧 reader 延迟关闭——
 * 在途请求仍持有旧引用继续安全读取（maxmind reader 线程安全），全部自然结束后才释放句柄。
 * 文件名带版本号（如 GeoLite2-City-2026.09.28.mmdb），新版本写到新文件，不存在对打开中文件的覆盖，Windows/Linux 行为一致。
 */
@Slf4j
@Component
public class MmdbRegistry {

    /** 旧 reader 在替换后保留的宽限期：覆盖 HTTP 超时以上的在途请求 */
    private static final long RETIRE_DELAY_SECONDS = 30;

    private final AtomicReference<DatabaseReader> cityReader = new AtomicReference<>();

    private final AtomicReference<DatabaseReader> asnReader = new AtomicReference<>();

    private volatile String cityVersion;

    private volatile String asnVersion;

    private final ScheduledExecutorService retirePool = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "mmdb-retire");
        t.setDaemon(true);
        return t;
    });

    public DatabaseReader city() {
        return cityReader.get();
    }

    public DatabaseReader asn() {
        return asnReader.get();
    }

    public String getCityVersion() {
        return cityVersion;
    }

    public String getAsnVersion() {
        return asnVersion;
    }

    public boolean cityReady() {
        return cityReader.get() != null;
    }

    public boolean asnReady() {
        return asnReader.get() != null;
    }

    /** 原子换入新 City 读取器，旧读取器延迟关闭 */
    public void swapCity(DatabaseReader reader, String version) {
        DatabaseReader old = cityReader.getAndSet(reader);
        cityVersion = version;
        retireLater(old);
    }

    /** 原子换入新 ASN 读取器，旧读取器延迟关闭 */
    public void swapAsn(DatabaseReader reader, String version) {
        DatabaseReader old = asnReader.getAndSet(reader);
        asnVersion = version;
        retireLater(old);
    }

    private void retireLater(DatabaseReader old) {
        if (old == null) {
            return;
        }
        retirePool.schedule(() -> {
            try {
                old.close();
                log.info("[geo-mmdb] 旧读取器已释放");
            } catch (IOException e) {
                log.warn("[geo-mmdb] 旧读取器释放失败：{}", e.getMessage());
            }
        }, RETIRE_DELAY_SECONDS, TimeUnit.SECONDS);
    }
}
