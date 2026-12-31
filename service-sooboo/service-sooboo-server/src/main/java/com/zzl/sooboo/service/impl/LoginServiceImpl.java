package com.zzl.sooboo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.PasswordUtil;
import com.zzl.sooboo.mapper.UserMapper;
import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;
import com.zzl.sooboo.model.entity.UserDO;
import com.zzl.sooboo.service.EmailCodeService;
import com.zzl.sooboo.service.LoginService;
import com.zzl.sooboo.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class LoginServiceImpl implements LoginService {
    @Resource
    private UserService userService;
    @Resource
    private UserMapper userMapper;
    @Resource
    private EmailCodeService emailCodeService;

    @Override
    public void login(LoginDTO dto) {
        UserDO userDO = userService.getByEmail(dto.email());
        if (userDO == null) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_NOT_FOUND);
        }
        if (!PasswordUtil.matches(dto.password(), userDO.getPassword())) {
            throw new BusinessException(CodeEnum.AUTH_PWD_FAIL);
        }
        // 登录成功
        loginSuccessHandler(userDO);
    }

    private void loginSuccessHandler(UserDO userDO) {
        SaLoginParameter loginParameter = new SaLoginParameter();
        loginParameter.setIsWriteHeader(true);
        StpUtil.login(userDO.getId(), loginParameter);
    }

    @Override
    public void regist(RegistDTO dto) {
        // 校验邮箱验证码
        emailCodeService.verify(dto.email(), dto.emailCode());

        UserDO userDO = userService.getByEmail(dto.email());
        if (userDO != null) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_EXIST);
        }
        // 注册成功
        userDO = new UserDO();
        userDO.setEmail(dto.email());
        userDO.setPassword(PasswordUtil.encode(dto.password()));
        userMapper.insert(userDO);

        loginSuccessHandler(userDO);
    }
}
