package com.zzl.sooboo.service;

import com.zzl.sooboo.model.entity.FencesUserDO;
import com.zzl.sooboo.model.vo.FencesUserInfoVO;

public interface FencesUserService {

    FencesUserDO getByEmail(String email);

    FencesUserInfoVO userInfo();

    boolean isPro();
}
