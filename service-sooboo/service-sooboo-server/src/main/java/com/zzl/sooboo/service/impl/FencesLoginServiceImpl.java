package com.zzl.sooboo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.PasswordUtil;
import com.zzl.sooboo.mapper.FencesUserMapper;
import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;
import com.zzl.sooboo.model.entity.FencesUserDO;
import com.zzl.sooboo.service.FencesEmailCodeService;
import com.zzl.sooboo.service.FencesLoginService;
import com.zzl.sooboo.service.FencesUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class FencesLoginServiceImpl implements FencesLoginService {

    @Resource
    private FencesUserService fencesUserService;
    @Resource
    private FencesUserMapper fencesUserMapper;
    @Resource
    private FencesEmailCodeService fencesEmailCodeService;

    @Override
    public void login(LoginDTO dto) {
        FencesUserDO fencesUserDO = fencesUserService.getByEmail(dto.email());
        if (fencesUserDO == null) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_NOT_FOUND);
        }
        if (!PasswordUtil.matches(dto.password(), fencesUserDO.getPassword())) {
            throw new BusinessException(CodeEnum.AUTH_PWD_FAIL);
        }
        loginSuccessHandler(fencesUserDO);
    }

    private void loginSuccessHandler(FencesUserDO fencesUserDO) {
        SaLoginParameter loginParameter = new SaLoginParameter();
        loginParameter.setIsWriteHeader(true);
        StpUtil.login(fencesUserDO.getId(), loginParameter);
    }

    @Override
    public void regist(RegistDTO dto) {
        fencesEmailCodeService.verify(dto.email(), dto.emailCode());

        FencesUserDO existing = fencesUserService.getByEmail(dto.email());
        if (existing != null) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_EXIST);
        }
        FencesUserDO fencesUserDO = new FencesUserDO();
        fencesUserDO.setEmail(dto.email());
        fencesUserDO.setPassword(PasswordUtil.encode(dto.password()));
        fencesUserMapper.insert(fencesUserDO);

        loginSuccessHandler(fencesUserDO);
    }
}
