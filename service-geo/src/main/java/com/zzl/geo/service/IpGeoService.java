package com.zzl.geo.service;

import com.zzl.geo.model.dto.IpLookupDTO;
import com.zzl.geo.model.vo.IpLocationVO;
import com.zzl.geo.model.vo.IpLookupBasicVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * IP 归属地查询服务。
 */
public interface IpGeoService {

    /**
     * 查询 IP 归属地：mmdb 命中 + 行政区划数据源增强（区号/货币/国旗/多语言等）。
     *
     * @param dto      入参（ip 为空时取请求方 IP）
     * @param request  原始请求（用于解析请求方 IP）
     */
    IpLocationVO lookup(IpLookupDTO dto, HttpServletRequest request);

    /**
     * 查询 IP 归属地：仅返回 GeoLite2 mmdb 原生字段（City + ASN），不做行政区划增强，全程零 DB 查询。
     *
     * @param dto      入参（ip 为空时取请求方 IP）
     * @param request  原始请求（用于解析请求方 IP）
     */
    IpLookupBasicVO lookupBasic(IpLookupDTO dto, HttpServletRequest request);
}
