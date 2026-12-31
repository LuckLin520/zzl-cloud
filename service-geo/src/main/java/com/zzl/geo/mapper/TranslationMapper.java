package com.zzl.geo.mapper;

import com.zzl.geo.model.entity.TranslationDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据源翻译 Mapper（仅批量写入临时影子表 geo_translation_stage）。
 */
@Mapper
public interface TranslationMapper {

    /** 翻译影子表批量插入（表名固定，无主表/影子表之分，聚合完成后 TRUNCATE） */
    int batchInsertStage(@Param("list") List<TranslationDO> list);
}
