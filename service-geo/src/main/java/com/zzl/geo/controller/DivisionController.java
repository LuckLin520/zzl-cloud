package com.zzl.geo.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.dto.CityQueryDTO;
import com.zzl.geo.model.dto.CountryDetailDTO;
import com.zzl.geo.model.dto.CountryQueryDTO;
import com.zzl.geo.model.dto.DivisionTreeDTO;
import com.zzl.geo.model.dto.StateQueryDTO;
import com.zzl.geo.model.vo.CityVO;
import com.zzl.geo.model.vo.CountryVO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.model.vo.StateVO;
import com.zzl.geo.service.DivisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 全球行政区划开放接口（数据源 dr5hn/countries-states-cities-database）。
 */
@RestController
@RequestMapping("/division")
@RequiredArgsConstructor
@Tag(name = "全球行政区划", description = "国家 / 州省 / 城市三级查询开放接口")
public class DivisionController {

    private final DivisionService divisionService;

    @GetMapping("/countries")
    @Operation(summary = "国家分页列表", description = "关键字（名称/ISO 码）+ 大洲过滤")
    public R<PageVO<CountryVO>> countries(@ParameterObject CountryQueryDTO dto) {
        return R.ok(divisionService.pageCountries(dto));
    }

    @GetMapping("/countries/detail")
    @Operation(summary = "国家详情", description = "按 ISO2/ISO3 查询，含时区与多语言名称")
    public R<CountryVO> countryDetail(@ParameterObject @Valid CountryDetailDTO dto) {
        return R.ok(divisionService.countryDetail(dto));
    }

    @GetMapping("/states")
    @Operation(summary = "州省分页列表", description = "countryCode 必填，支持类型与关键字过滤")
    public R<PageVO<StateVO>> states(@ParameterObject @Valid StateQueryDTO dto) {
        return R.ok(divisionService.pageStates(dto));
    }

    @GetMapping("/cities")
    @Operation(summary = "城市分页列表", description = "countryCode / stateCode 至少传一个，支持关键字过滤")
    public R<PageVO<CityVO>> cities(@ParameterObject @Valid CityQueryDTO dto) {
        return R.ok(divisionService.pageCities(dto));
    }

    @GetMapping("/tree")
    @Operation(summary = "国家行政区划树", description = "一次返回该国全部州省（懒加载树）；withCities=true 时携带城市，仅适合城市数少的国家")
    public R<PageVO<StateVO>> tree(@ParameterObject @Valid DivisionTreeDTO dto) {
        return R.ok(divisionService.divisionTree(dto));
    }
}
