package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.StateDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 州省 Mapper。
 */
@Mapper
public interface StateMapper extends BaseMapper<StateDO> {

    /** 多值批量插入（表名传 geo_state / geo_state_stage，主表/影子表共用），时间列由 SQL NOW() 填充 */
    int batchInsert(@Param("table") String table, @Param("list") List<StateDO> list);
}
