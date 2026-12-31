package com.zzl.sooboo.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.utils.R;
import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;
import com.zzl.sooboo.model.vo.FencesUserInfoVO;
import com.zzl.sooboo.service.FencesEmailCodeService;
import com.zzl.sooboo.service.FencesLoginService;
import com.zzl.sooboo.service.FencesUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/fencesAuth")
@Tag(name = "Fences认证")
public class FencesAuthController {

    @Resource
    private FencesLoginService fencesLoginService;
    @Resource
    private FencesUserService fencesUserService;
    @Resource
    private FencesEmailCodeService fencesEmailCodeService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public R login(@RequestBody LoginDTO dto) {
        fencesLoginService.login(dto);
        return R.ok();
    }

    @Operation(summary = "注册")
    @PostMapping("/regist")
    public R regist(@RequestBody RegistDTO dto) {
        fencesLoginService.regist(dto);
        return R.ok();
    }

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/sendCode")
    public R sendCode(@RequestParam @NotBlank String email) {
        fencesEmailCodeService.sendCode(email);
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
    public R<FencesUserInfoVO> userInfo() {
        FencesUserInfoVO vo = fencesUserService.userInfo();
        return R.ok(vo);
    }

}
