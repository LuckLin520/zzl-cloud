package com.zzl.sooboo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.sooboo.mapper.UserSyncMapper;
import com.zzl.sooboo.model.dto.UserSyncDTO;
import com.zzl.sooboo.model.entity.UserSyncDO;
import com.zzl.sooboo.model.enums.SyncTypeEnum;
import com.zzl.sooboo.service.UserService;
import com.zzl.sooboo.service.UserSyncService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户同步数据服务实现：基于 (user_id, type) 的 upsert。
 *
 * @author Lucklin
 */
@Service
public class UserSyncServiceImpl implements UserSyncService {

    @Resource
    private UserSyncMapper userSyncMapper;
    @Resource
    private UserService userService;

    @Override
    public void sync(UserSyncDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<UserSyncDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserSyncDO::getUserId, userId);
        queryWrapper.eq(UserSyncDO::getType, dto.type());
        UserSyncDO existDo = userSyncMapper.selectOne(queryWrapper);
        if (existDo == null) {
            UserSyncDO userSyncDO = new UserSyncDO();
            userSyncDO.setUserId(userId);
            userSyncDO.setType(dto.type());
            userSyncDO.setContent(dto.content());
            userSyncMapper.insert(userSyncDO);
        } else {
            if (SyncTypeEnum.SCRIPT.equals(dto.type()) && !userService.isPro()) {
                throw new BusinessException(CodeEnum.PRO_VERSION_REQUIRED);
            } else if (SyncTypeEnum.DATA_SOURCE.equals(dto.type())) {

            }
            existDo.setContent(dto.content());
            userSyncMapper.updateById(existDo);
        }
    }

    @Override
    public List<UserSyncDO> listAll() {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<UserSyncDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserSyncDO::getUserId, userId);
        return userSyncMapper.selectList(queryWrapper);
    }

    @Override
    public UserSyncDO getByType(SyncTypeEnum type) {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<UserSyncDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserSyncDO::getUserId, userId);
        queryWrapper.eq(UserSyncDO::getType, type);
        return userSyncMapper.selectOne(queryWrapper);
    }
}
