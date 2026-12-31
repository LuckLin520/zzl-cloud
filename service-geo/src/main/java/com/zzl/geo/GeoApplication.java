package com.zzl.geo;

import com.zzl.commonbase.banner.BootstrapPrint;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * IP 归属地 + 全球行政区划开放 API 服务启动类。
 * <p>
 * 数据源（均通过 GitHub Release 自动更新，见 updater 包）：
 * <ul>
 *     <li>P3TERX/GeoLite.mmdb —— 每日发布的 GeoLite2 City/ASN mmdb，IP 归属地</li>
 *     <li>dr5hn/countries-states-cities-database —— 全球国家/州省/城市数据库，行政区划</li>
 * </ul>
 */
@EnableScheduling
@EnableAsync
@ConfigurationPropertiesScan
@SpringBootApplication
public class GeoApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(GeoApplication.class, args);
        BootstrapPrint.info(context);
    }

}
