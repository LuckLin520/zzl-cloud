package com.zzl.sooboo;

import com.zzl.commonbase.banner.BootstrapPrint;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Sooboo 服务启动类
 */
//@EnableDiscoveryClient
@EnableAsync
@SpringBootApplication
public class SoobooApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SoobooApplication.class, args);
        BootstrapPrint.info(context);
    }

}
