package com.zzl.geo.platform.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.utils.R;
import com.zzl.geo.platform.model.dto.ChangePasswordDTO;
import com.zzl.geo.platform.model.dto.LoginDTO;
import com.zzl.geo.platform.model.dto.RegisterDTO;
import com.zzl.geo.platform.model.vo.LoginVO;
import com.zzl.geo.platform.model.vo.UserVO;
import com.zzl.geo.platform.service.AuthService;
import com.zzl.geo.platform.service.EmailCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开放平台账号：注册（邮箱验证码）/登录/资料（Sa-Token 会话，token 经 header `satoken` 携带）。
 */
@Validated
@Tag(name = "平台账号")
@RestController
@RequestMapping("/portal/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailCodeService emailCodeService;

    @PostMapping("/sendCode")
    @Operation(summary = "发送邮箱验证码（注册用）", description = "6 位数字，5 分钟有效；60 秒内不可重复发送")
    public R<Void> sendCode(@RequestParam @NotBlank @Email String email) {
        emailCodeService.sendCode(email.trim().toLowerCase());
        return R.ok();
    }

    @PostMapping("/register")
    @Operation(summary = "注册", description = "邮箱验证码校验通过后创建账号并直接登录，新用户按平台配置赠送体验余额")
    public R<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return R.ok(authService.register(dto));
    }

    @PostMapping("/login")
    @Operation(summary = "登录")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    @PostMapping("/me")
    @Operation(summary = "当前用户信息（含余额）")
    public R<UserVO> me() {
        return R.ok(authService.me());
    }

    @PutMapping("/password")
    @Operation(summary = "修改密码")
    public R<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        authService.changePassword(StpUtil.getLoginIdAsLong(), dto.getOldPassword(), dto.getNewPassword());
        return R.ok();
    }
}
