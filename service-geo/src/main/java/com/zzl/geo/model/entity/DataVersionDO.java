package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数据集版本标记（geolite / csc），dataset 为主键，导入成功后 upsert。
 */
@Data
@TableName("geo_data_version")
public class DataVersionDO {

    @TableId(type = IdType.INPUT)
    private String dataset;

    /** 当前版本（Release tag） */
    private String version;

    /** 版本明细（记录数等） */
    private String detail;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
