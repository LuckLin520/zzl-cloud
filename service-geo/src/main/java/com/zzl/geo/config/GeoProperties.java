package com.zzl.geo.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * geo 服务配置。
 */
@Data
@ConfigurationProperties(prefix = "geo")
public class GeoProperties {

    private Storage data = new Storage();

    private Update update = new Update();

    private Portal portal = new Portal();

    @Data
    public static class Storage {

        /** 数据文件目录（mmdb 存放处；容器内挂载 named volume，dev 为本地目录） */
        private String dir = "./data";
    }

    @Data
    public static class Update {

        /** 数据源自动更新总开关（关闭后仅使用本地已有数据） */
        private boolean enabled = true;

        /** GitHub 下载镜像前缀（如 https://ghproxy.net/），空则直连；仅作用于文件下载，Release 查询 API 始终直连 */
        private String mirror = "";

        /**
         * HTTP 代理（Release 查询与文件下载共用）。dev 访问 GitHub 困难时指向本机系统代理；
         * 空则直连（prod 网络通畅无需配置）。
         */
        private String proxyHost = "";

        /** HTTP 代理端口，配合 proxy-host 使用 */
        private int proxyPort = 0;

        private GeoLite geoLite = new GeoLite();

        private Csc csc = new Csc();
    }

    /** 开放平台（用户体系/API Key/按次计费 + Next.js 门户）配置 */
    @Data
    public static class Portal {

        /** 门户前端跨域来源（Next.js 官网/控制台），生产改为实际域名 */
        private List<String> corsOrigins = List.of("http://localhost:3000");

        /** 新用户注册赠送余额（元），0 表示不赠送 */
        private BigDecimal registerGift = new BigDecimal("1.00");

        /** 引导管理员初始密码（仅当系统中不存在 ADMIN 时用于创建 admin 账号，创建后可在后台修改）；须在配置中显式指定 */
        private String adminInitPassword;

        /** 单用户 API Key 数量上限 */
        private int maxKeysPerUser = 20;
    }

    @Data
    public static class GeoLite {

        /** GeoLite2 数据源（P3TERX/GeoLite.mmdb，每日发布）开关 */
        private boolean enabled = true;

        /** 是否加载/更新 City 库（含国家、省州、城市、经纬度、时区、邮编） */
        private boolean city = true;

        /** 是否加载/更新 ASN 库（IP 所属自治系统与运营商） */
        private boolean asn = true;

        /**
         * 独立检查 cron：上游每日 ~14:20（北京时间）发布，错峰在其后检查可当天拿到新版本；
         * 发布延迟时由次日检查/手动触发/重启兜底。检查本身是版本对比，调密无成本。
         */
        private String cron = "0 30 15 * * ?";
    }

    @Data
    public static class Csc {

        /** 行政区划数据源（dr5hn/countries-states-cities-database）开关 */
        private boolean enabled = true;

        /** 独立检查 cron：上游每日 ~00:30（北京时间）发布，错峰在其后检查 */
        private String cron = "0 40 0 * * ?";
    }
}
