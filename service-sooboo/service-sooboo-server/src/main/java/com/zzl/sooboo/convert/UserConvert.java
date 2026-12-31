package com.zzl.sooboo.convert;

import com.zzl.sooboo.model.vo.UserInfoVO;
import com.zzl.sooboo.model.entity.UserDO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserConvert {
    UserInfoVO toUserInfoVO(UserDO userDO);
}
