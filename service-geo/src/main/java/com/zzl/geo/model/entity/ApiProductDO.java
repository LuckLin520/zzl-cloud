package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 计费商品（api_product）：一个商品对应一个计费接口，按次扣费。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("api_product")
public class ApiProductDO extends BaseDO {

    /** 商品编码（如 ip.lookup） */
    private String code;

    private String method;

    /** 接口路径（精确匹配，如 /ip/lookup） */
    private String path;

    private String nameZh;

    private String nameEn;

    private String descZh;

    private String descEn;

    /** 单价（元/次） */
    private BigDecimal price;

    /** 1 启用 0 下架 */
    private Integer enabled;

    private Integer sort;
}
