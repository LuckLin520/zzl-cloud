package com.zzl.geo.updater;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据集更新轨迹：记录每次检查/更新的结果，供 /geo/data/status 观测。
 */
@Data
@Component
public class UpdateTrace {

    private final Map<String, Trace> traces = new ConcurrentHashMap<>();

    public void checking(String dataset) {
        trace(dataset).lastCheckAt = LocalDateTime.now();
    }

    public void ok(String dataset, String message) {
        Trace t = trace(dataset);
        t.lastResult = message;
        t.lastError = null;
        t.lastSuccessAt = LocalDateTime.now();
    }

    public void fail(String dataset, String error) {
        Trace t = trace(dataset);
        t.lastError = error;
    }

    public Trace trace(String dataset) {
        return traces.computeIfAbsent(dataset, k -> new Trace());
    }

    @Data
    public static class Trace {
        private LocalDateTime lastCheckAt;
        private LocalDateTime lastSuccessAt;
        private String lastResult;
        private String lastError;
    }
}
