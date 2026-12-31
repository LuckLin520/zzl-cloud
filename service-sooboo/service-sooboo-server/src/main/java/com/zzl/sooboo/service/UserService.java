package com.zzl.sooboo.service;

import com.zzl.sooboo.model.entity.UserDO;
import com.zzl.sooboo.model.vo.UserInfoVO;

public interface UserService {

    UserDO getByEmail(String email);

    UserInfoVO userInfo();

    boolean isPro();
}
