package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 余额流水（api_balance_tx）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("api_balance_tx")
public class BalanceTxDO extends BaseDO {

    private Long userId;

    /** RECHARGE 充值 / GIFT 赠送 / CONSUME 消费 / ADJUST 调整 */
    private String type;

    /** 变动金额（正入负出） */
    private BigDecimal amount;

    /** 变动后余额 */
    private BigDecimal balanceAfter;

    private String remark;

    /** 操作人（管理员充值/调整时） */
    private Long operatorId;
}
