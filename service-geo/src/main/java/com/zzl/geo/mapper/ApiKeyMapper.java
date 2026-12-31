package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.ApiKeyDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ApiKeyMapper extends BaseMapper<ApiKeyDO> {

    /** 更新最近使用时间（调用频控在服务层，避免每次调用都写库） */
    @Update("UPDATE api_key SET last_used_at = NOW() WHERE id = #{id}")
    int touchLastUsed(@Param("id") Long id);
}
