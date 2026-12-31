package com.zzl.geo.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.dto.IpLookupDTO;
import com.zzl.geo.model.vo.IpLocationVO;
import com.zzl.geo.model.vo.IpLookupBasicVO;
import com.zzl.geo.service.IpGeoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 域名/IP 归属地开放接口。
 */
@RestController
@RequestMapping("/ip")
@RequiredArgsConstructor
@Tag(name = "域名/IP 归属地", description = "域名/IP 归属地与 ASN 查询开放接口，支持 IPv4/IPv6 及域名入参，多语言返回")
public class IpGeoController {

    private final IpGeoService ipGeoService;

    /** 基础版（原 /ip/lookup/mmdb）：仅 mmdb 原生字段，零 DB 查询 */
    @GetMapping("/lookup")
    @Operation(summary = "查询 域名/IP 归属地（基础版）", description = "payload 支持 IPv4/IPv6 或域名（自动 DNS 解析），为空时查询请求方 IP；返回国家/省州/城市/经纬度/时区/邮编/ASN 等基础字段，不含行政区划增强信息；lang 指定名称返回语言")
    public R<IpLookupBasicVO> lookupBasic(@ParameterObject IpLookupDTO dto, HttpServletRequest request) {
        return R.ok(ipGeoService.lookupBasic(dto, request));
    }

    /** 增强版：mmdb + CSC 国家级增强合并视图 */
    @GetMapping("/lookup/pro")
    @Operation(summary = "查询 域名/IP 归属地（增强版）", description = "payload 支持 IPv4/IPv6 或域名（自动 DNS 解析），为空时查询请求方 IP（X-Forwarded-For/X-Real-IP/remoteAddr）；返回国家/省州/城市/经纬度/时区/邮编/ASN 及区号、货币、国旗等多语言增强信息")
    public R<IpLocationVO> lookup(@ParameterObject IpLookupDTO dto, HttpServletRequest request) {
        return R.ok(ipGeoService.lookup(dto, request));
    }
}
