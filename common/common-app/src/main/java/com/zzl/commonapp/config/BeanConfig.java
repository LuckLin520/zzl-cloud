package com.zzl.commonapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@ComponentScan(basePackages = "com.zzl.commonapp")
public class BeanConfig {

//    @Bean
//    public Executor customThreadPoolTaskExecutor() {
//        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
//        int corePoolSize = Runtime.getRuntime().availableProcessors();
//        executor.setCorePoolSize(corePoolSize);
//        executor.setMaxPoolSize(corePoolSize * 2 + 1);
//        executor.setQueueCapacity(100);
//        executor.setKeepAliveSeconds(3);
//        executor.setThreadNamePrefix("customThreadPool-execute-");
//        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
//        executor.initialize();
//        return executor;
//    }
}

