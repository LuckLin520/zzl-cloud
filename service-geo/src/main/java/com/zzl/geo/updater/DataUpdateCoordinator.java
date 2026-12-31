package com.zzl.geo.updater;

import com.zzl.geo.config.GeoProperties;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 数据更新协调器：GeoLite2 与行政区划两个数据源的检查/更新入口，全部按数据集分开执行、日志分开打印。
 * <p>
 * 触发面：启动引导（就绪后异步、两个数据集串行各查各的）、按数据集各自的 cron 定时检查（贴合上游发布时间）、
 * 手动触发（单数据集）。所有入口共用一把 CAS 锁——定时撞手动、或启动串行链与手动重叠时后到者自动跳过。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataUpdateCoordinator {

    private final GeoLiteUpdater geoLiteUpdater;

    private final CscUpdater cscUpdater;

    private final GeoProperties properties;

    private final AtomicBoolean running = new AtomicBoolean(false);

    /** 正在更新的数据集（null=空闲），供状态接口按数据集展示 */
    private volatile String runningDataset;

    /** 各数据集最近一次触发来源与时间 */
    private final Map<String, TriggerInfo> lastTriggers = new ConcurrentHashMap<>();

    public static final String DATASET_GEOLITE = "geolite";

    public static final String DATASET_CSC = "csc";

    public boolean isRunning() {
        return running.get();
    }

    public boolean isDatasetUpdating(String dataset) {
        return dataset.equals(runningDataset);
    }

    public TriggerInfo lastTrigger(String dataset) {
        return lastTriggers.get(dataset);
    }

    /** 某数据集最近一次触发信息 */
    public record TriggerInfo(String trigger, LocalDateTime triggerAt) {
    }

    /** 启动引导：服务就绪后异步检查。两个数据集串行（共用 CAS 锁，并行会有一方被跳过而非排队），日志各自输出 */
    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() {
        if (!properties.getUpdate().isEnabled()) {
            log.warn("[geo-update] geo.update.enabled=false，数据自动更新已关闭，仅使用本地已有数据");
            return;
        }
        Thread.ofVirtual().name("geo-update-startup").start(() -> {
            refreshDataset(DATASET_GEOLITE, "startup");
            refreshDataset(DATASET_CSC, "startup");
        });
    }

    /** GeoLite2 每日检查：上游（P3TERX）每日 ~14:20（北京时间）发布，错峰在其后 */
    @Scheduled(cron = "${geo.update.geo-lite.cron:0 30 15 * * ?}")
    public void scheduledGeoLite() {
        refreshDatasetAsync(DATASET_GEOLITE, "scheduled");
    }

    /** 行政区划每日检查：上游（dr5hn）每日 ~00:30（北京时间）发布，错峰在其后 */
    @Scheduled(cron = "${geo.update.csc.cron:0 40 0 * * ?}")
    public void scheduledCsc() {
        refreshDatasetAsync(DATASET_CSC, "scheduled");
    }

    /** 异步检查/更新单个数据集（定时调度 / 手动触发共用；导入耗时分钟级，不能占住调用线程） */
    public void refreshDatasetAsync(String dataset, String trigger) {
        Thread.ofVirtual().name("geo-update-" + dataset).start(() -> refreshDataset(dataset, trigger));
    }

    /** 检查/更新单个数据集；已有任务在跑时返回 false 并跳过 */
    public boolean refreshDataset(String dataset, String trigger) {
        if (!running.compareAndSet(false, true)) {
            log.info("[geo-update] 已有更新任务在执行，跳过本次触发（{}）", trigger);
            return false;
        }
        try {
            long start = System.currentTimeMillis();
            markTrigger(dataset, trigger);
            log.info("[geo-update] 开始数据源检查/更新（{}，触发：{}）", dataset, trigger);
            UpdateOutcome outcome = runDataset(dataset, () -> DATASET_CSC.equals(dataset)
                    ? cscUpdater.refresh(trigger)
                    : geoLiteUpdater.refresh(trigger));
            logSummary(trigger, start, List.of(outcome));
            return true;
        } finally {
            running.set(false);
        }
    }

    /** 标记当前正在更新的数据集（状态接口按数据集展示 updating），结束时清空 */
    private UpdateOutcome runDataset(String dataset, Supplier<UpdateOutcome> step) {
        runningDataset = dataset;
        try {
            return safely(dataset, step);
        } finally {
            runningDataset = null;
        }
    }

    private void markTrigger(String dataset, String trigger) {
        lastTriggers.put(dataset, new TriggerInfo(trigger, LocalDateTime.now()));
    }

    private void logSummary(String trigger, long start, List<UpdateOutcome> outcomes) {
        String summary = outcomes.stream().map(UpdateOutcome::render).collect(Collectors.joining("；"));
        log.info("[geo-update] 检查/更新完成（触发：{}，总耗时 {}）：{}", trigger,
                UpdateOutcome.humanDuration(System.currentTimeMillis() - start), summary);
    }

    private UpdateOutcome safely(String dataset, Supplier<UpdateOutcome> step) {
        try {
            return step.get();
        } catch (Exception e) {
            log.error("[geo-update] {} 数据集更新出现未预期异常", dataset, e);
            return UpdateOutcome.failed(dataset, "未预期异常：" + e.getMessage(), System.currentTimeMillis());
        }
    }
}
