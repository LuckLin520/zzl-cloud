package com.zzl.commonapp.config.utils;

import cn.hutool.core.util.ObjectUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import lombok.SneakyThrows;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;

import java.util.Comparator;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 手动 hibernate-validator校验工具类
 * <p>
 * 参考文档：http://docs.jboss.org/hibernate/validator/5.4/reference/en-US/html_single/
 */
@Component
public class SpringValidUtils {

    private static Validator VALIDATOR;

    public SpringValidUtils(Validator validator) {
        VALIDATOR = validator;
    }

    /**
     * 手动校验
     *
     * @param dto    待校验对象
     * @param groups 待校验的组
     * @throws ValidationException 校验不通过，则报ValidationException异常
     */
    @SneakyThrows
    public static <T> void validate(T dto, Class<?>... groups) {
        Set<ConstraintViolation<T>> constraintViolations = VALIDATOR.validate(dto, groups);
        Set<FieldError> fieldErrors = constraintViolations.stream().map(v -> new FieldError("", v.getPropertyPath().toString(), v.getMessage())).collect(Collectors.toSet());
        if (ObjectUtil.isNotEmpty(fieldErrors))
            throw new ValidationException(getErrorMsg(fieldErrors));
    }
    @SneakyThrows
    public static <T> void validate(T dto, Runnable errorCallback) {
        Set<ConstraintViolation<T>> constraintViolations = VALIDATOR.validate(dto);
        Set<FieldError> fieldErrors = constraintViolations.stream().map(v -> new FieldError("", v.getPropertyPath().toString(), v.getMessage())).collect(Collectors.toSet());
        if (ObjectUtil.isNotEmpty(fieldErrors)) {
            errorCallback.run();
            throw new ValidationException(getErrorMsg(fieldErrors));
        }
    }

    public static String getErrorMsg(Set<FieldError> fieldErrors) {
        String spacer = ", ";
        StringBuilder str = new StringBuilder();
        fieldErrors.stream().sorted(Comparator.comparing(FieldError::getField)).forEach((error) -> {
            str.append(error.getField());
            // 不是中文加空格
            if (!Locale.CHINESE.getLanguage().equals(LocaleContextHolder.getLocale().getLanguage())) {
                str.append(" ");
            }
            str.append(error.getDefaultMessage() + spacer);
        });
        // 去除首尾间隔符
        StringBuilder regStr = new StringBuilder();
        regStr.append("^").append(spacer).append("*|").append(spacer).append("*$");
        return str.toString().replaceAll(regStr.toString(), "");
    }
}

