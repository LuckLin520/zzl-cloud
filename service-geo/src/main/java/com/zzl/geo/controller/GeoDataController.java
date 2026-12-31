package com.zzl.geo.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.vo.GeoDataStatusVO;
import com.zzl.geo.updater.DataUpdateCoordinator;
import com.zzl.geo.updater.GeoLiteUpdater;
import com.zzl.geo.updater.MmdbRegistry;
import com.zzl.geo.updater.UpdateTrace;
import com.zzl.geo.mapper.CityMapper;
import com.zzl.geo.mapper.CountryMapper;
import com.zzl.geo.mapper.DataVersionMapper;
import com.zzl.geo.mapper.StateMapper;
import com.zzl.geo.model.entity.DataVersionDO;
import com.zzl.geo.updater.CscUpdater;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.function.Consumer;

/**
 * 数据源管理接口（更新状态观测 + 按数据集手动触发，供运维/联调使用；暂无权限体系）。
 */
@Slf4j
@RestController
@RequestMapping("/data")
@RequiredArgsConstructor
@Tag(name = "数据源管理", description = "IP 库/行政区划数据集的版本状态与手动刷新")
public class GeoDataController {

    private final DataUpdateCoordinator coordinator;

    private final MmdbRegistry registry;

    private final UpdateTrace trace;

    private final CountryMapper countryMapper;

    private final StateMapper stateMapper;

    private final CityMapper cityMapper;

    private final DataVersionMapper dataVersionMapper;

    @GetMapping("/status")
    @Operation(summary = "数据源状态", description = "各数据集当前版本、就绪状态、最近触发来源/时间、最近检查结果与记录数")
    public R<GeoDataStatusVO> status() {
        GeoDataStatusVO vo = new GeoDataStatusVO();

        GeoDataStatusVO.GeoLite geolite = new GeoDataStatusVO.GeoLite();
        geolite.setUpdating(coordinator.isDatasetUpdating(DataUpdateCoordinator.DATASET_GEOLITE));
        fillTrigger(geolite::setLastTrigger, geolite::setLastTriggerAt, DataUpdateCoordinator.DATASET_GEOLITE);
        geolite.setCityVersion(registry.getCityVersion());
        geolite.setAsnVersion(registry.getAsnVersion());
        geolite.setCityReady(registry.cityReady());
        geolite.setAsnReady(registry.asnReady());
        UpdateTrace.Trace geoTrace = trace.trace(GeoLiteUpdater.DATASET);
        geolite.setLastCheckAt(geoTrace.getLastCheckAt());
        geolite.setLastResult(geoTrace.getLastResult());
        geolite.setLastError(geoTrace.getLastError());
        vo.setGeolite(geolite);

        GeoDataStatusVO.Csc csc = new GeoDataStatusVO.Csc();
        csc.setUpdating(coordinator.isDatasetUpdating(DataUpdateCoordinator.DATASET_CSC));
        fillTrigger(csc::setLastTrigger, csc::setLastTriggerAt, DataUpdateCoordinator.DATASET_CSC);
        DataVersionDO version = dataVersionMapper.selectById(CscUpdater.DATASET);
        if (version != null) {
            csc.setVersion(version.getVersion());
            csc.setDetail(version.getDetail());
        }
        csc.setCountryCount(countryMapper.selectCount(null));
        csc.setStateCount(stateMapper.selectCount(null));
        csc.setCityCount(cityMapper.selectCount(null));
        UpdateTrace.Trace cscTrace = trace.trace(CscUpdater.DATASET);
        csc.setLastCheckAt(cscTrace.getLastCheckAt());
        csc.setLastResult(cscTrace.getLastResult());
        csc.setLastError(cscTrace.getLastError());
        vo.setCsc(csc);
        return R.ok(vo);
    }

    /** 回填某数据集最近一次触发来源与时间 */
    private void fillTrigger(Consumer<String> triggerSetter, Consumer<LocalDateTime> triggerAtSetter, String dataset) {
        DataUpdateCoordinator.TriggerInfo info = coordinator.lastTrigger(dataset);
        if (info != null) {
            triggerSetter.accept(info.trigger());
            triggerAtSetter.accept(info.triggerAt());
        }
    }

    @PostMapping("/refresh/geolite")
    @Operation(summary = "手动触发 GeoLite2 数据源更新", description = "异步执行一轮「远端版本检查 + 按需下载热替换」，立即返回；data=true 已投递 / false 已有任务在跑被跳过，进度看 /data/status 或日志")
    public R<Boolean> refreshGeoLite() {
        return R.ok(acceptManual("geolite"));
    }

    @PostMapping("/refresh/csc")
    @Operation(summary = "手动触发行政区划数据源更新", description = "异步执行一轮「远端版本检查 + 按需导入影子表换名」，立即返回；data=true 已投递 / false 已有任务在跑被跳过，进度看 /data/status 或日志")
    public R<Boolean> refreshCsc() {
        return R.ok(acceptManual("csc"));
    }

    /** 快速拒绝已在跑的任务（最终以协调器 CAS 锁为准，此处只是免投递） */
    private boolean acceptManual(String dataset) {
        if (coordinator.isRunning()) {
            log.info("[geo-data] 已有更新任务在执行，未投递手动触发（{}）", dataset);
            return false;
        }
        coordinator.refreshDatasetAsync(dataset, "manual");
        return true;
    }
}
