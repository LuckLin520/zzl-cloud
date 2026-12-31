package com.zzl.geo.updater;

import lombok.Getter;

/**
 * 单个数据集一轮检查/更新的结果：协调器据此在每轮结束时输出汇总日志（有无更新、版本变化、记录数、耗时）。
 */
@Getter
public class UpdateOutcome {

    public enum State {
        /** 远端无新版本 */
        UP_TO_DATE,
        /** 完成了一次更新 */
        UPDATED,
        /** 本轮失败（旧数据继续服务） */
        FAILED,
        /** 数据源被配置关闭 */
        DISABLED
    }

    private final String dataset;

    private final State state;

    /** 明细：版本变化、记录数、失败原因等 */
    private final String detail;

    /** 本轮该数据集检查/更新耗时（毫秒） */
    private final long costMs;

    private UpdateOutcome(String dataset, State state, String detail, long startAt) {
        this.dataset = dataset;
        this.state = state;
        this.detail = detail;
        this.costMs = System.currentTimeMillis() - startAt;
    }

    public static UpdateOutcome upToDate(String dataset, String detail, long startAt) {
        return new UpdateOutcome(dataset, State.UP_TO_DATE, detail, startAt);
    }

    public static UpdateOutcome updated(String dataset, String detail, long startAt) {
        return new UpdateOutcome(dataset, State.UPDATED, detail, startAt);
    }

    public static UpdateOutcome failed(String dataset, String detail, long startAt) {
        return new UpdateOutcome(dataset, State.FAILED, detail, startAt);
    }

    public static UpdateOutcome disabled(String dataset, long startAt) {
        return new UpdateOutcome(dataset, State.DISABLED, null, startAt);
    }

    /** 渲染为单行：geolite=无更新[City 无更新（2026.09.28），耗时 0.5s] */
    public String render() {
        return dataset + "=" + stateText() + "[" + detail + "，耗时 " + humanDuration(costMs) + "]";
    }

    private String stateText() {
        return switch (state) {
            case UP_TO_DATE -> "无更新";
            case UPDATED -> "已更新";
            case FAILED -> "失败";
            case DISABLED -> "未启用";
        };
    }

    /** 毫秒转人类可读时长 */
    public static String humanDuration(long ms) {
        if (ms < 1000) {
            return ms + "ms";
        }
        long seconds = ms / 1000;
        if (seconds < 60) {
            return seconds + "." + (ms % 1000) / 100 + "s";
        }
        return (seconds / 60) + "分" + (seconds % 60) + "秒";
    }
}
