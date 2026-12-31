package com.zzl.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@ConfigurationProperties(prefix = "lin-crypto")
@Component
@Data
public class CryptoConfig {
    private boolean enabled;
    private List<String> cryptoWhitelist;
}
