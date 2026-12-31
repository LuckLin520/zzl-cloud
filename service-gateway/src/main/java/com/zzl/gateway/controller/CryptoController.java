package com.zzl.gateway.controller;

import com.zzl.gateway.utils.CryptoUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 加密相关公开端点。
 */
@RestController
public class CryptoController {
    @Value("${spring.profiles.active}")
    private String active;

    @PostMapping("/decrypt")
    public Map<String, String> test(@RequestBody Map<String, String> dto) {
        if (!active.equals("dev")) return null;
        return CryptoUtils.decryptReqAndRes(dto.get("reqCT"), dto.get("resCT"));
    }

}
