package com.zzl.commonbase.banner;

import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

@Slf4j
public class BootstrapPrint {
    /**
     * 打印应用访问信息
     *
     * @param application
     */
    public static void info(ConfigurableApplicationContext application) {
        Environment env = application.getEnvironment();
        //获取本机ip
        String host = NetUtil.localIpv4s().stream().filter(v -> !v.endsWith(".1")).toList().get(0);

        String context_path = env.getProperty("server.servlet.context-path");
        context_path = StrUtil.length(context_path) > 1 ? context_path : "";
        String server_port = env.getProperty("server.port");
        log.info("""
                  \n----------------------------------------------------------
                    Application '{}' is running! Access URLs:
                    Local:     http://localhost:{}{}
                    External:  http://{}:{}{}
                    Doc:       http://{}:{}{}/doc.html
                  ----------------------------------------------------------
                  """,
                env.getProperty("spring.application.name"),
                server_port,
                context_path,
                host,
                server_port,
                context_path,
                host,
                server_port,
                context_path);
    }
}

