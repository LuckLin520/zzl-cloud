package com.zzl.paytest.service;

import com.zzl.paytest.model.dto.CaptureOrderDTO;
import com.zzl.paytest.model.dto.CreateOrderDTO;
import com.zzl.paytest.model.dto.QueryOrderDTO;
import com.zzl.paytest.model.vo.CreateOrderVO;
import com.zzl.paytest.model.vo.OrderDetailVO;
import com.zzl.paytest.model.vo.SdkConfigVO;

import java.util.List;

/**
 * PayPal 测试订单闭环服务。
 */
public interface PayTestOrderService {

    /**
     * 下单：本地落单 + 调 PayPal 建单，返回 PayPal 订单 ID 供前端弹窗按钮使用。
     */
    CreateOrderVO createOrder(CreateOrderDTO dto);

    /**
     * 捕获付款：买家在弹窗内批准后真正扣款；重复调用按幂等处理，不重复报错。
     */
    OrderDetailVO captureOrder(CaptureOrderDTO dto);

    /**
     * 查询订单详情。
     */
    OrderDetailVO getOrder(QueryOrderDTO dto);

    /**
     * 查询最近订单列表，便于本地排查。
     */
    List<OrderDetailVO> listOrders(Integer limit);

    /**
     * 获取弹窗支付所需的前端配置（clientId + JS SDK 地址）。
     */
    SdkConfigVO getSdkConfig();
}
