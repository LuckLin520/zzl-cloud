package com.zzl.sooboo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzl.sooboo.convert.FencesUserConvert;
import com.zzl.sooboo.mapper.FencesUserMapper;
import com.zzl.sooboo.model.entity.FencesUserDO;
import com.zzl.sooboo.model.vo.FencesUserInfoVO;
import com.zzl.sooboo.service.FencesUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class FencesUserServiceImpl implements FencesUserService {

    @Resource
    private FencesUserMapper fencesUserMapper;
    @Resource
    private FencesUserConvert fencesUserConvert;

    @Override
    public FencesUserDO getByEmail(String email) {
        LambdaQueryWrapper<FencesUserDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FencesUserDO::getEmail, email);
        return fencesUserMapper.selectOne(queryWrapper);
    }

    @Override
    public FencesUserInfoVO userInfo() {
        Long loginId = StpUtil.getLoginIdAsLong();
        FencesUserDO fencesUserDO = fencesUserMapper.selectById(loginId);
        FencesUserInfoVO vo = fencesUserConvert.toFencesUserInfoVO(fencesUserDO);
        vo.setServerTime(LocalDateTime.now());
        return vo;
    }

    @Override
    public boolean isPro() {
        LocalDateTime proExpireTime = userInfo().getProExpireTime();
        return proExpireTime != null && proExpireTime.isAfter(LocalDateTime.now());
    }
}
