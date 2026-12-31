package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.ApiUserDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface ApiUserMapper extends BaseMapper<ApiUserDO> {

    /** 扣费：余额充足才扣（原子），返回影响行数；并发下 0 行 = 余额不足 */
    @Update("UPDATE api_user SET balance = balance - #{price} WHERE id = #{userId} AND balance >= #{price}")
    int deduct(@Param("userId") Long userId, @Param("price") BigDecimal price);

    /** 加钱（充值/赠送/调整）：amount 为正；负数调整时要求结果不为负 */
    @Update("<script>UPDATE api_user SET balance = balance + #{amount} WHERE id = #{userId}" +
            "<if test=\"amount &lt; 0\"> AND balance + #{amount} &gt;= 0</if>" +
            "</script>")
    int addBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Select("SELECT balance FROM api_user WHERE id = #{userId}")
    BigDecimal selectBalance(@Param("userId") Long userId);
}
