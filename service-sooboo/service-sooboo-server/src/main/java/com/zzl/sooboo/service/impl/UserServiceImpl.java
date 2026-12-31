package com.zzl.sooboo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzl.sooboo.convert.UserConvert;
import com.zzl.sooboo.mapper.UserMapper;
import com.zzl.sooboo.model.entity.UserDO;
import com.zzl.sooboo.model.vo.UserInfoVO;
import com.zzl.sooboo.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {
    @Resource
    private UserMapper userMapper;
    @Resource
    private UserConvert userConvert;


    @Override
    public UserDO getByEmail(String email) {
        LambdaQueryWrapper<UserDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserDO::getEmail, email);
        return userMapper.selectOne(queryWrapper);
    }

    @Override
    public UserInfoVO userInfo() {
        Long loginId = StpUtil.getLoginIdAsLong();
        UserDO userDO = userMapper.selectById(loginId);
        UserInfoVO userInfoVO = userConvert.toUserInfoVO(userDO);
        userInfoVO.setServerTime(LocalDateTime.now());
        return userInfoVO;
    }

    @Override
    public boolean isPro() {
        LocalDateTime proExpireTime = userInfo().getProExpireTime();
        return proExpireTime != null && proExpireTime.isAfter(LocalDateTime.now());
    }
}
