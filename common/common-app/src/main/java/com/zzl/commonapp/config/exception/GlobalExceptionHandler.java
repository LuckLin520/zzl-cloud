package com.zzl.commonapp.config.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.zzl.commonapp.config.utils.SpringValidUtils;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.R;
import jakarta.validation.ConstraintViolation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.validation.ConstraintViolationException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public R error(Exception e) {
        if (e.getCause() instanceof BusinessException) {// 在FeignDecoder中抛出BusinessException依然会走顶级异常
            BusinessException businessException = (BusinessException) e.getCause();
            log.error("全局异常{}转换到业务异常......", e.getClass().getName());
            return this.error(businessException);
        }
        e.printStackTrace();
        log.error("全局异常----：" + e.getMessage());
        // 只返回异常类名称
        return R.error(e.getClass().getName());
    }

    // 自定义异常处理
    @ExceptionHandler(BusinessException.class)
    @ResponseBody
    public R error(BusinessException e) {
//        e.printStackTrace();
        log.error("业务异常----：{}", e.getMessage());
        return ObjectUtil.isEmpty(e.getCode()) ? R.error() : R.error(e);
    }

    // 验证异常处理
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public R error(MethodArgumentNotValidException e) {
        e.printStackTrace();
        log.error("数据验证异常----：{}", e.getMessage());
        Set<FieldError> fieldErrors = new HashSet<>(e.getBindingResult().getFieldErrors());
        return R.error(SpringValidUtils.getErrorMsg(fieldErrors));
    }

    // 表单/Query 参数绑定校验异常处理（GET 接口的 DTO 校验走这里；MethodArgumentNotValidException 是其子类，优先命中上面的处理器）
    @ExceptionHandler(BindException.class)
    @ResponseBody
    public R error(BindException e) {
        log.error("参数绑定校验异常----：{}", e.getMessage());
        Set<FieldError> fieldErrors = new HashSet<>(e.getBindingResult().getFieldErrors());
        return R.error(SpringValidUtils.getErrorMsg(fieldErrors));
    }
    // @RequestParam参数验证异常处理
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseBody
    public R error(ConstraintViolationException e) {
        e.printStackTrace();
        log.error("@RequestParam参数验证异常----：{}", e.getMessage());
        String spacer = ", ";
        List<String> msgList = e.getConstraintViolations().stream().map(ConstraintViolation::getMessage).collect(Collectors.toList());
        String msg = String.join(spacer, msgList);
        return R.error(msg);
    }

    // 数据完整性违规异常处理
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseBody
    public R error(DataIntegrityViolationException e) {
        e.printStackTrace();
        log.error("数据完整性违规异常{}，异常类型{}", e.getMessage(), e.getClass());
        // 获取错误信息
        Pattern pattern = Pattern.compile("Data truncation: Data too long for column '(.+)' at");
        Matcher matcher = pattern.matcher(e.getMessage());
        if (matcher.find()) {
            return R.error(String.format("%s数据超出长度限制", StringUtils.underlineToCamel(matcher.group(1))));
        }
        return R.error(CodeEnum.DATA_INTEGRITY_VIOLATION);
    }

    // SaToken无角色/权限异常处理
    @ExceptionHandler(cn.dev33.satoken.exception.NotRoleException.class)
    @ResponseBody
    public R error(cn.dev33.satoken.exception.NotRoleException e) {
        log.error("SaToken无权限异常----：{}", e.getMessage());
        return R.error(CodeEnum.AUTH_NO_PERMISSION);
    }

    // SaToken未登录异常处理
    @ExceptionHandler(NotLoginException.class)
    @ResponseBody
    public R error(NotLoginException e) {
        // 打印堆栈，以供调试
        e.printStackTrace();

        // 判断场景值，定制化异常信息
        if(e.getType().equals(NotLoginException.NOT_TOKEN)) {
            return R.error(CodeEnum.AUTH_NOT_LOGIN);
        } else if(e.getType().equals(NotLoginException.INVALID_TOKEN)) {
            return R.error(CodeEnum.AUTH_NOT_LOGIN);
        }
        return R.error(CodeEnum.AUTH_LOGIN_EXPIRE);
//        else if(nle.getType().equals(NotLoginException.TOKEN_TIMEOUT)) {
//            return R.error(CodeEnum.AUTH_LOGIN_EXPIRE);
//        }
//        else if(nle.getType().equals(NotLoginException.BE_REPLACED)) {
//            message = "token 已被顶下线";
//        }
//        else if(nle.getType().equals(NotLoginException.KICK_OUT)) {
//            message = "token 已被踢下线";
//        }
//        else if(nle.getType().equals(NotLoginException.TOKEN_FREEZE)) {
//            message = "token 已被冻结";
//        }
//        else if(nle.getType().equals(NotLoginException.NO_PREFIX)) {
//            message = "未按照指定前缀提交 token";
//        }
//        else {
//            message = "当前会话未登录";
//        }

    }
}

