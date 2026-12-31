package com.zzl.sooboo.service;

import com.zzl.sooboo.model.dto.UserSyncDTO;
import com.zzl.sooboo.model.entity.UserSyncDO;
import com.zzl.sooboo.model.enums.SyncTypeEnum;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 用户同步数据服务：每个用户同类型仅保留一条记录。
 *
 * @author Lucklin
 */
public interface UserSyncService {

    List<UserSyncDO> listAll();

    void sync(UserSyncDTO dto);

    /**
     * 查询当前登录用户指定类型的同步记录，不存在返回 {@code null}。
     *
     * @param type 同步类型
     * @return 同步记录
     */
    UserSyncDO getByType(SyncTypeEnum type);
}
