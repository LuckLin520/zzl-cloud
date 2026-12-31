package com.zzl.geo.updater;

import com.maxmind.geoip2.DatabaseReader;
import com.zzl.geo.config.GeoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GeoLite2 数据源更新器（数据源：P3TERX/GeoLite.mmdb，每日发布 Release，tag 形如 2026.09.28）。
 * <p>
 * 更新策略：版本号文件名（GeoLite2-City-{tag}.mmdb）—— 新版本写新文件，绝不覆盖打开中的文件；
 * 下载 → 校验（构建 DatabaseReader 即解析 metadata，坏文件直接暴露）→ 换入注册表 → 延迟清理旧版本文件。
 * 任何一步失败都不影响旧数据在线服务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeoLiteUpdater {

    public static final String DATASET = "geolite";

    private static final String REPO_OWNER = "P3TERX";

    private static final String REPO_NAME = "GeoLite.mmdb";

    private static final String CITY_ASSET = "GeoLite2-City.mmdb";

    private static final String ASN_ASSET = "GeoLite2-ASN.mmdb";

    /** 版本文件名：前缀-{tag}.mmdb */
    private static final Pattern VERSIONED_FILE = Pattern.compile("^(.+)-(\\d{4}\\.\\d{2}\\.\\d{2})\\.mmdb$");

    private static final long STALE_CLEAN_DELAY_SECONDS = 60;

    /** 下载重试次数与基础退避（GitHub 链路偶发 reset/停滞，短暂重试即可恢复） */
    private static final int DOWNLOAD_ATTEMPTS = 3;

    private static final long RETRY_BACKOFF_SECONDS = 5;

    private final GitHubReleaseClient releaseClient;

    private final MmdbRegistry registry;

    private final GeoProperties properties;

    private final UpdateTrace trace;

    private final ScheduledExecutorService cleanPool = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "mmdb-clean");
        t.setDaemon(true);
        return t;
    });

    /**
     * 检查并按需更新。启动引导与定时/手动刷新共用此入口：
     * 本地无读取器时优先从数据目录加载（秒级可用），远端 tag 更新才下载。
     */
    public UpdateOutcome refresh(String trigger) {
        long start = System.currentTimeMillis();
        GeoProperties.Update update = properties.getUpdate();
        if (!update.isEnabled() || !update.getGeoLite().isEnabled()) {
            return UpdateOutcome.disabled(DATASET, start);
        }
        trace.checking(DATASET);
        GitHubReleaseClient.Release release = releaseClient.latest(REPO_OWNER, REPO_NAME);
        if (release == null || release.tagName() == null) {
            String reason = "查询 GitHub 最新 Release 失败，沿用本地数据";
            trace.fail(DATASET, reason);
            return UpdateOutcome.failed(DATASET, reason, start);
        }
        String tag = release.tagName();
        GeoProperties.GeoLite conf = update.getGeoLite();
        List<String> parts = new ArrayList<>(2);
        boolean anyUpdated = false;
        boolean anyFailed = false;
        if (conf.isCity()) {
            DbResult r = ensureLoaded("City", "GeoLite2-City", CITY_ASSET, tag, release);
            anyUpdated |= r.updated();
            anyFailed |= r.failed();
            parts.add(r.note());
        }
        if (conf.isAsn()) {
            DbResult r = ensureLoaded("ASN", "GeoLite2-ASN", ASN_ASSET, tag, release);
            anyUpdated |= r.updated();
            anyFailed |= r.failed();
            parts.add(r.note());
        }
        String detail = String.join("，", parts);
        if (anyFailed) {
            return UpdateOutcome.failed(DATASET, detail, start);
        }
        return anyUpdated
                ? UpdateOutcome.updated(DATASET, detail, start)
                : UpdateOutcome.upToDate(DATASET, detail, start);
    }

    /** 单库（City/ASN）的处理结果片段 */
    private record DbResult(boolean updated, boolean failed, String note) {}

    private DbResult ensureLoaded(String label, String filePrefix, String assetName, String remoteTag,
                                  GitHubReleaseClient.Release release) {
        String current = "GeoLite2-City".equals(filePrefix) ? registry.getCityVersion() : registry.getAsnVersion();
        // 启动引导：本地尚无读取器时，先加载数据目录中版本最新的库文件（无需联网即可恢复服务）
        if (current == null) {
            current = loadLatestFromDisk(filePrefix);
        }
        if (remoteTag.equals(current)) {
            trace.ok(DATASET, label + " 已是最新：" + remoteTag);
            return new DbResult(false, false, label + " 无更新（" + remoteTag + "）");
        }
        String assetUrl = release.assetUrl(assetName);
        if (assetUrl == null) {
            String reason = "Release " + remoteTag + " 缺少资产 " + assetName;
            trace.fail(DATASET, reason);
            return new DbResult(false, true, label + " 失败：" + reason);
        }
        try {
            updateDatabase(assetUrl, filePrefix, remoteTag, current);
            String change = current == null ? "首次加载 " + remoteTag : current + " -> " + remoteTag;
            trace.ok(DATASET, label + " 已更新：" + change);
            return new DbResult(true, false, label + " " + change);
        } catch (Exception e) {
            log.error("[geo-lite] {} 更新失败（本地版本 {} 继续服务）", filePrefix, current, e);
            trace.fail(DATASET, label + " 更新失败：" + e.getMessage());
            return new DbResult(false, true, label + " 失败：" + e.getMessage());
        }
    }

    private void updateDatabase(String assetUrl, String filePrefix, String tag, String currentVersion) throws Exception {
        Path dir = dataDir();
        Files.createDirectories(dir);
        Path file = dir.resolve(filePrefix + "-" + tag + ".mmdb");
        if (!Files.exists(file)) {
            long bytes = downloadWithRetry(assetUrl, file);
            log.info("[geo-lite] 已下载 {} {}（{} KB）", filePrefix, tag, bytes / 1024);
        }
        try {
            swapIn(file, filePrefix, tag);
        } catch (Exception first) {
            // 本地残留的旧坏文件（此前下载失败/损坏）：删除后重下一次，再失败才放弃
            Files.deleteIfExists(file);
            log.warn("[geo-lite] {} 打开失败（{}），删除后重试下载", file.getFileName(), first.getMessage());
            downloadWithRetry(assetUrl, file);
            swapIn(file, filePrefix, tag);
        }
        scheduleStaleCleanup(filePrefix, tag);
        log.info("[geo-lite] {} 生效版本：{} -> {}", filePrefix, currentVersion, tag);
    }

    private long downloadWithRetry(String assetUrl, Path file) throws Exception {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Exception last = null;
        for (int attempt = 1; attempt <= DOWNLOAD_ATTEMPTS; attempt++) {
            try {
                long bytes = releaseClient.download(assetUrl, file);
                return bytes;
            } catch (Exception e) {
                last = e;
                Files.deleteIfExists(tmp);
                if (attempt == DOWNLOAD_ATTEMPTS) {
                    break;
                }
                log.warn("[geo-lite] 下载失败（第 {}/{} 次）：{}，{}s 后重试", attempt, DOWNLOAD_ATTEMPTS,
                        e.getMessage(), RETRY_BACKOFF_SECONDS * attempt);
                Thread.sleep(RETRY_BACKOFF_SECONDS * attempt * 1000);
            }
        }
        throw last;
    }

    /** 构建 reader（构造即校验 metadata）并原子换入注册表 */
    private void swapIn(Path file, String filePrefix, String tag) throws IOException {
        DatabaseReader reader = new DatabaseReader.Builder(file.toFile()).build();
        if ("GeoLite2-City".equals(filePrefix)) {
            registry.swapCity(reader, tag);
        } else {
            registry.swapAsn(reader, tag);
        }
    }

    /** 从数据目录加载版本最新的库文件，返回加载到的版本号；无可用文件返回 null */
    private String loadLatestFromDisk(String filePrefix) {
        Path dir = dataDir();
        if (!Files.isDirectory(dir)) {
            return null;
        }
        Path best = null;
        String bestTag = null;
        List<Path> stale = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, filePrefix + "-*.mmdb")) {
            for (Path p : stream) {
                Matcher m = VERSIONED_FILE.matcher(p.getFileName().toString());
                if (!m.matches() || !filePrefix.equals(m.group(1))) {
                    continue;
                }
                String fileTag = m.group(2);
                if (bestTag == null || fileTag.compareTo(bestTag) > 0) {
                    if (best != null) {
                        stale.add(best);
                    }
                    best = p;
                    bestTag = fileTag;
                } else {
                    stale.add(p);
                }
            }
        } catch (IOException e) {
            log.warn("[geo-lite] 扫描数据目录失败：{}", e.getMessage());
            return null;
        }
        if (best == null) {
            return null;
        }
        try {
            swapIn(best, filePrefix, bestTag);
            log.info("[geo-lite] {} 已从本地加载：{}", filePrefix, best.getFileName());
            scheduleStaleCleanup(filePrefix, bestTag);
            return bestTag;
        } catch (Exception e) {
            log.error("[geo-lite] 本地 {} 加载失败，将在远端检查后重新下载：{}", best.getFileName(), e.getMessage());
            return null;
        }
    }

    /** 延迟清理同前缀的旧版本文件：旧 reader 已在 30s 后释放，60s 后清理文件句柄必然已关闭 */
    private void scheduleStaleCleanup(String filePrefix, String currentTag) {
        cleanPool.schedule(() -> {
            Path dir = dataDir();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, filePrefix + "-*.mmdb")) {
                for (Path p : stream) {
                    Matcher m = VERSIONED_FILE.matcher(p.getFileName().toString());
                    if (m.matches() && !currentTag.equals(m.group(2))) {
                        Files.deleteIfExists(p);
                        log.info("[geo-lite] 已清理旧版本文件 {}", p.getFileName());
                    }
                }
            } catch (IOException e) {
                log.warn("[geo-lite] 清理旧版本文件失败：{}", e.getMessage());
            }
        }, STALE_CLEAN_DELAY_SECONDS, TimeUnit.SECONDS);
    }

    private Path dataDir() {
        return Path.of(properties.getData().getDir());
    }
}
