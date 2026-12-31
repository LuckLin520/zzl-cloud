package com.zzl.geo.service;

import com.zzl.geo.model.dto.CityQueryDTO;
import com.zzl.geo.model.dto.CountryDetailDTO;
import com.zzl.geo.model.dto.CountryQueryDTO;
import com.zzl.geo.model.dto.DivisionTreeDTO;
import com.zzl.geo.model.dto.StateQueryDTO;
import com.zzl.geo.model.vo.CityVO;
import com.zzl.geo.model.vo.CountryVO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.model.vo.StateVO;
import jakarta.validation.Valid;

/**
 * 全球行政区划查询服务。
 */
public interface DivisionService {

    PageVO<CountryVO> pageCountries(@Valid CountryQueryDTO dto);

    CountryVO countryDetail(@Valid CountryDetailDTO dto);

    PageVO<StateVO> pageStates(@Valid StateQueryDTO dto);

    PageVO<CityVO> pageCities(@Valid CityQueryDTO dto);

    PageVO<StateVO> divisionTree(@Valid DivisionTreeDTO dto);
}
