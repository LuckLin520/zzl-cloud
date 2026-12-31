package com.zzl.paytest;

import com.zzl.commonbase.banner.BootstrapPrint;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * PayPal 沙箱弹窗支付闭环测试服务启动类
 */
@SpringBootApplication
public class PaytestApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(PaytestApplication.class, args);
        BootstrapPrint.info(context);
    }

}
