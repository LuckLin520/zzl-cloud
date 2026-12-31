package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数据源状态视图（/geo/data/status）。触发/耗时信息按数据集各自归属。
 */
@Data
@Schema(description = "数据源状态")
public class GeoDataStatusVO {

    @Schema(description = "GeoLite2 IP 库状态")
    private GeoLite geolite;

    @Schema(description = "行政区划数据状态")
    private Csc csc;

    @Data
    @Schema(description = "GeoLite2 状态")
    public static class GeoLite {

        @Schema(description = "该数据集是否有更新任务正在执行")
        private Boolean updating;

        @Schema(description = "最近一次触发来源：startup / scheduled / manual")
        private String lastTrigger;

        @Schema(description = "最近一次触发时间")
        private LocalDateTime lastTriggerAt;

        @Schema(description = "City 库当前版本（Release tag）")
        private String cityVersion;

        @Schema(description = "ASN 库当前版本")
        private String asnVersion;

        @Schema(description = "City 库是否已就绪")
        private Boolean cityReady;

        @Schema(description = "ASN 库是否已就绪")
        private Boolean asnReady;

        @Schema(description = "最近检查时间")
        private LocalDateTime lastCheckAt;

        @Schema(description = "最近一次检查/更新结果")
        private String lastResult;

        @Schema(description = "最近一次错误")
        private String lastError;
    }

    @Data
    @Schema(description = "行政区划状态")
    public static class Csc {

        @Schema(description = "该数据集是否有更新任务正在执行")
        private Boolean updating;

        @Schema(description = "最近一次触发来源：startup / scheduled / manual")
        private String lastTrigger;

        @Schema(description = "最近一次触发时间")
        private LocalDateTime lastTriggerAt;

        @Schema(description = "当前版本（Release tag）")
        private String version;

        @Schema(description = "版本明细（记录数）")
        private String detail;

        @Schema(description = "国家条数")
        private Long countryCount;

        @Schema(description = "州省条数")
        private Long stateCount;

        @Schema(description = "城市条数")
        private Long cityCount;

        @Schema(description = "最近检查时间")
        private LocalDateTime lastCheckAt;

        @Schema(description = "最近一次检查/更新结果")
        private String lastResult;

        @Schema(description = "最近一次错误")
        private String lastError;
    }
}
