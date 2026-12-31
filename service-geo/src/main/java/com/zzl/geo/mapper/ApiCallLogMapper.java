package com.zzl.geo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.geo.model.entity.ApiCallLogDO;
import com.zzl.geo.platform.model.vo.DailyStatVO;
import com.zzl.geo.platform.model.vo.ProductStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ApiCallLogMapper extends BaseMapper<ApiCallLogDO> {

    /** 按日聚合（某用户或全平台）。userId 为空时统计全平台 */
    @Select("<script>SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS calls," +
            " IFNULL(SUM(cost), 0) AS cost, IFNULL(SUM(success = 1), 0) AS successCalls" +
            " FROM api_call_log WHERE create_time &gt;= #{since}" +
            "<if test=\"userId != null\"> AND user_id = #{userId}</if>" +
            " GROUP BY day ORDER BY day</script>")
    List<DailyStatVO> sumDaily(@Param("userId") Long userId, @Param("since") String since);

    /** 按商品聚合 */
    @Select("<script>SELECT product_code AS productCode, COUNT(*) AS calls, IFNULL(SUM(cost), 0) AS cost" +
            " FROM api_call_log WHERE create_time &gt;= #{since} AND product_code IS NOT NULL" +
            "<if test=\"userId != null\"> AND user_id = #{userId}</if>" +
            " GROUP BY product_code ORDER BY calls DESC</script>")
    List<ProductStatVO> sumByProduct(@Param("userId") Long userId, @Param("since") String since);

    /** 费用汇总（userId 为空统计全平台） */
    @Select("<script>SELECT IFNULL(SUM(cost), 0) FROM api_call_log WHERE create_time &gt;= #{since}" +
            "<if test=\"userId != null\"> AND user_id = #{userId}</if></script>")
    BigDecimal sumCost(@Param("userId") Long userId, @Param("since") String since);
}
