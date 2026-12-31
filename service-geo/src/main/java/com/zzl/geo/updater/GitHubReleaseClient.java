package com.zzl.geo.updater;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.zzl.geo.config.GeoProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * GitHub Release 客户端：查询最新 Release（tag + 资产下载地址）与流式下载资产文件。
 * <p>
 * Release 查询走 REST API（未鉴权限额 60 次/小时，本服务每日仅数次，绰绰有余）；
 * 文件下载走 releases 下载链路（302 跳转到 CDN），支持配置镜像前缀加速。
 */
@Slf4j
@Component
public class GitHubReleaseClient {

    private static final String GITHUB_PREFIX = "https://github.com/";

    private final String mirror;

    private final RestClient apiClient;

    private final HttpClient downloadClient;

    public GitHubReleaseClient(GeoProperties properties) {
        this.mirror = properties.getUpdate().getMirror();
        // Release 查询与文件下载共用同一个 HttpClient（代理、重定向、超时行为一致）
        HttpClient.Builder builder = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15));
        String proxyHost = properties.getUpdate().getProxyHost();
        if (proxyHost != null && !proxyHost.isBlank() && properties.getUpdate().getProxyPort() > 0) {
            builder.proxy(ProxySelector.of(new InetSocketAddress(proxyHost, properties.getUpdate().getProxyPort())));
        }
        this.downloadClient = builder.build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(this.downloadClient);
        this.apiClient = RestClient.builder()
                .baseUrl("https://api.github.com")
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.USER_AGENT, "zzl-geo-service")
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .build();
    }

    /**
     * 查询仓库最新 Release；网络失败/限流时返回 null，由调用方记录并保留本地旧数据继续服务。
     */
    public Release latest(String owner, String repo) {
        try {
            return apiClient.get()
                    .uri("/repos/{owner}/{repo}/releases/latest", owner, repo)
                    .retrieve()
                    .body(Release.class);
        } catch (Exception e) {
            log.warn("[geo-release] 查询 {}/releases/latest 失败：{}", repo, e.getMessage());
            return null;
        }
    }

    /**
     * 打开资产文件的下载流（由调用方负责关闭，可流式处理大文件）。
     * <p>
     * 流带停滞看门狗：超过 {@link #STALL_TIMEOUT} 无新数据时强制关闭底层连接，
     * 避免连接半死导致更新线程永久卡死（进而占住更新锁）。
     */
    public InputStream openStream(String url) throws Exception {
        HttpResponse<InputStream> resp = downloadClient.send(request(url), HttpResponse.BodyHandlers.ofInputStream());
        if (resp.statusCode() != 200) {
            try (InputStream body = resp.body()) {
                body.readAllBytes();
            }
            throw new IllegalStateException("下载失败 HTTP " + resp.statusCode() + "：" + applyMirror(url));
        }
        return new StallGuardInputStream(resp.body());
    }

    /**
     * 流式下载文件到目标路径（先写 .tmp 再原子改名，避免残留半成品）。
     *
     * @return 下载字节数
     */
    public long download(String url, Path target) throws Exception {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        long bytes;
        try (InputStream in = openStream(url)) {
            bytes = in.transferTo(Files.newOutputStream(tmp));
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        return bytes;
    }

    private HttpRequest request(String url) {
        return HttpRequest.newBuilder(applyMirror(url))
                .header(HttpHeaders.USER_AGENT, "zzl-geo-service")
                .GET()
                .build();
    }

    /** 无新数据的停滞判定时长（连接死而不断时强制失败，交给下轮重试） */
    private static final Duration STALL_TIMEOUT = Duration.ofSeconds(30);

    /** 停滞检查间隔 */
    private static final Duration STALL_CHECK_INTERVAL = Duration.ofSeconds(5);

    private static final ScheduledExecutorService WATCHDOG = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "download-watchdog");
        t.setDaemon(true);
        return t;
    });

    /**
     * 带停滞看门狗的输入流：仅当单次 read 阻塞超过停滞阈值（连接死而不断）时由后台线程关闭底层流，
     * 消费端暂不读取（如边解析边入库）不会被误杀。
     */
    static final class StallGuardInputStream extends FilterInputStream {

        private final long stallTimeoutNanos;
        private final AtomicBoolean inFlight = new AtomicBoolean(false);
        private volatile long readStartNanos = System.nanoTime();
        private volatile boolean finished = false;
        private final ScheduledFuture<?> task = WATCHDOG.scheduleWithFixedDelay(
                this::check, STALL_CHECK_INTERVAL.toSeconds(), STALL_CHECK_INTERVAL.toSeconds(), TimeUnit.SECONDS);

        StallGuardInputStream(InputStream in) {
            super(in);
            this.stallTimeoutNanos = STALL_TIMEOUT.toNanos();
        }

        private void check() {
            if (finished) {
                task.cancel(false);
                return;
            }
            // 只看当前是否真的阻塞在 read 上；两次 read 之间的业务处理（解析/入库）不算停滞
            if (inFlight.get() && System.nanoTime() - readStartNanos > stallTimeoutNanos) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // 底层流关闭异常不影响看门狗退出
                }
            }
        }

        @Override
        public int read() throws IOException {
            readStartNanos = System.nanoTime();
            inFlight.set(true);
            try {
                int b = in.read();
                if (b == -1) {
                    finished = true;
                    task.cancel(false);
                }
                return b;
            } finally {
                inFlight.set(false);
            }
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            readStartNanos = System.nanoTime();
            inFlight.set(true);
            try {
                int n = in.read(b, off, len);
                if (n == -1) {
                    finished = true;
                    task.cancel(false);
                }
                return n;
            } finally {
                inFlight.set(false);
            }
        }

        @Override
        public void close() throws IOException {
            finished = true;
            task.cancel(false);
            super.close();
        }
    }

    /** 配置了镜像前缀时，把 github.com 的下载地址替换为镜像地址 */
    private URI applyMirror(String url) {
        if (mirror != null && !mirror.isBlank() && url.startsWith(GITHUB_PREFIX)) {
            url = mirror.endsWith("/") ? mirror + url.substring(GITHUB_PREFIX.length())
                    : mirror + "/" + url.substring(GITHUB_PREFIX.length());
        }
        return URI.create(url);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Release(
            @JsonProperty("tag_name") String tagName,
            @JsonProperty("assets") List<Asset> assets) {

        /** 按资产名取下载地址；不存在返回 null */
        public String assetUrl(String name) {
            if (assets == null) {
                return null;
            }
            return assets.stream()
                    .filter(a -> name.equals(a.name()))
                    .map(Asset::browserDownloadUrl)
                    .findFirst()
                    .orElse(null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Asset(
            @JsonProperty("name") String name,
            @JsonProperty("browser_download_url") String browserDownloadUrl) {
    }
}
