package com.zzl.geo.platform.service;

import cn.hutool.core.util.HexUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.config.GeoProperties;
import com.zzl.geo.mapper.ApiKeyMapper;
import com.zzl.geo.model.entity.ApiKeyDO;
import com.zzl.geo.platform.model.vo.ApiKeyCreatedVO;
import com.zzl.geo.platform.model.vo.ApiKeyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

/**
 * API Key：明文仅创建时返回一次，库中存 SHA-256；禁用/删除即时生效（每次调用实时校验）。
 */
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static final String KEY_PREFIX = "zzl-";

    private final ApiKeyMapper keyMapper;
    private final GeoProperties props;

    public List<ApiKeyDO> listByUser(Long userId) {
        return keyMapper.selectList(Wrappers.<ApiKeyDO>lambdaQuery()
                .eq(ApiKeyDO::getUserId, userId)
                .orderByDesc(ApiKeyDO::getCreateTime));
    }

    public ApiKeyCreatedVO create(Long userId, String name) {
        long count = keyMapper.selectCount(Wrappers.<ApiKeyDO>lambdaQuery().eq(ApiKeyDO::getUserId, userId));
        int max = props.getPortal().getMaxKeysPerUser();
        if (count >= max) {
            throw new BusinessException("每个账号最多创建 " + max + " 个 API Key，请先删除不再使用的密钥");
        }
        String key = KEY_PREFIX + HexUtil.encodeHexStr(randomBytes());
        ApiKeyDO entity = new ApiKeyDO();
        entity.setUserId(userId);
        entity.setName(name);
        entity.setKeyPrefix(key.substring(0, 12));
        entity.setKeyHash(SecureUtil.sha256(key));
        entity.setStatus(1);
        entity.setCreateTime(LocalDateTime.now());
        keyMapper.insert(entity);

        ApiKeyCreatedVO vo = new ApiKeyCreatedVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setKeyPrefix(entity.getKeyPrefix());
        vo.setStatus(entity.getStatus());
        vo.setCreateTime(entity.getCreateTime());
        vo.setKey(key);
        return vo;
    }

    /** 启停（仅属主） */
    public void updateStatus(Long userId, Long keyId, Integer status) {
        ApiKeyDO update = new ApiKeyDO();
        update.setId(keyId);
        update.setStatus(status);
        update.setUpdateTime(LocalDateTime.now());
        int rows = keyMapper.update(update, Wrappers.<ApiKeyDO>lambdaUpdate()
                .eq(ApiKeyDO::getId, keyId)
                .eq(ApiKeyDO::getUserId, userId));
        if (rows == 0) {
            throw new BusinessException("密钥不存在");
        }
    }

    /** 删除（仅属主） */
    public void delete(Long userId, Long keyId) {
        int rows = keyMapper.delete(Wrappers.<ApiKeyDO>lambdaQuery()
                .eq(ApiKeyDO::getId, keyId)
                .eq(ApiKeyDO::getUserId, userId));
        if (rows == 0) {
            throw new BusinessException("密钥不存在");
        }
    }

    public ApiKeyVO toVO(ApiKeyDO entity) {
        return ApiKeyVO.of(entity);
    }

    private byte[] randomBytes() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
}
