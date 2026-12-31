package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.DataVersionDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据集版本 Mapper。
 * <p>
 * 不用 INSERT ... ON DUPLICATE KEY：MyBatis-Plus 的 jsqlparser 拦截器解析不了 MySQL 8 的行别名语法，
 * 走「先查后写」等价实现（更新器有 CAS 锁，无并发竞争）。
 */
@Mapper
public interface DataVersionMapper extends BaseMapper<DataVersionDO> {
}
