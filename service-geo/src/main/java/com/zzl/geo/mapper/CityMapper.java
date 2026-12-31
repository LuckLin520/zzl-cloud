package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.CityDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 城市 Mapper。
 */
@Mapper
public interface CityMapper extends BaseMapper<CityDO> {

    /** 多值批量插入（表名传 geo_city / geo_city_stage，主表/影子表共用），时间列由 SQL NOW() 填充 */
    int batchInsert(@Param("table") String table, @Param("list") List<CityDO> list);

    /** 表内是否存在任意一行（EXISTS 短路，版本检查守卫用，避免 COUNT(*) 全索引扫描） */
    @Select("SELECT EXISTS(SELECT 1 FROM geo_city)")
    boolean hasAny();
}
