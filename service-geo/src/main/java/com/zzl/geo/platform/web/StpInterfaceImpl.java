package com.zzl.geo.platform.web;

import cn.dev33.satoken.stp.StpInterface;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.model.entity.ApiUserDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sa-Token 角色数据源：api_user.role（USER/ADMIN）。
 */
@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final ApiUserMapper userMapper;

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        ApiUserDO user = userMapper.selectById(Long.valueOf(loginId.toString()));
        return user == null ? List.of() : List.of(user.getRole());
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // 权限全部按角色判定，无独立权限点
        return List.of();
    }
}
