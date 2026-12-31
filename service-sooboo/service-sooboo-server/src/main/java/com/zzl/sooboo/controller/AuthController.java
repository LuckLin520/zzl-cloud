package com.zzl.sooboo.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.utils.R;
import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;
import com.zzl.sooboo.model.dto.UserSyncDTO;
import com.zzl.sooboo.model.entity.UserSyncDO;
import com.zzl.sooboo.model.enums.SyncTypeEnum;
import com.zzl.sooboo.model.vo.UserInfoVO;
import com.zzl.sooboo.service.EmailCodeService;
import com.zzl.sooboo.service.LoginService;
import com.zzl.sooboo.service.UserService;
import com.zzl.sooboo.service.UserSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/auth")
@Tag(name = "认证")
public class AuthController {
    @Resource
    private LoginService loginService;
    @Resource
    private UserService userService;
    @Resource
    private EmailCodeService emailCodeService;
    @Resource
    private UserSyncService userSyncService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public R login(@RequestBody LoginDTO dto) {
        loginService.login(dto);
        return R.ok();
    }

    @Operation(summary = "注册")
    @PostMapping("/regist")
    public R regist(@RequestBody RegistDTO dto) {
        loginService.regist(dto);
        return R.ok();
    }

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/sendCode")
    public R sendCode(@RequestParam @NotBlank String email) {
        emailCodeService.sendCode(email);
        return R.ok();
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R logout() {
        StpUtil.logout();
        return R.ok();
    }

    @Operation(summary = "获取用户信息")
    @PostMapping("/userInfo")
    public R<UserInfoVO> userInfo() {
        UserInfoVO userInfoVO = userService.userInfo();
        return R.ok(userInfoVO);
    }

    @Operation(summary = "同步数据")
    @PostMapping("/syncData")
    public R syncData(@Valid @RequestBody UserSyncDTO dto) {
        userSyncService.sync(dto);
        return R.ok();
    }

    @Operation(summary = "查询同步数据")
    @PostMapping("/getSyncDataByType")
    public R<UserSyncDO> getSyncData(@RequestParam Integer type) {
        return R.ok(userSyncService.getByType(SyncTypeEnum.fromValue(type)));
    }

}
