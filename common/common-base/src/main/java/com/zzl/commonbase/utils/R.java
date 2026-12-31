package com.zzl.commonbase.utils;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Lucklin
 * @remark 返回 工具类
 */
@Getter
public class R<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "状态")
    private Boolean success;

    @Schema(description = "错误码")
    private Integer code;

    @Schema(description = "错误信息")
    private String msg;

    @Schema(description = "返回值")
    private T data;

    private R() {
    }
    public static R ok() {
        R r = new R();
        r.setSuccess(true);
        r.setCode(CodeEnum.SUCCESS.getCode());
        r.setMsg(CodeEnum.SUCCESS.getMsg());
        return r;
    }
    public static <T> R<Map<String, T>> ok(String key, T value) {
        Map<String, T> data = new HashMap<>();
        data.put(key, value);
        return R.ok(data);
    }
    public static <T> R<T> ok(T data) {
        return R.ok().setData(data);
    }
    public static R error() {
        R r = new R();
        r.setSuccess(false);
        r.setCode(CodeEnum.FAIL.getCode());
        r.setMsg(CodeEnum.FAIL.getMsg());
        return r;
    }
    public static R error(String msg) {
        return R.error().setMsg(msg);
    }
    public static R error(CodeEnum codeEnum) {
        return R.error().setCode(codeEnum.getCode()).setMsg(codeEnum.getMsg());
    }
    public static R error(BusinessException e) {
        return R.error().setCode(e.getCode()).setMsg(e.getMessage());
    }

    /**
     * 通用处理
     */
    public static R handle(boolean success) {
        return success ? R.ok() : R.error();
    }

    /**
     * setter标记为private，需要指定code和msg时建议定义枚举使用R.error(CodeEnum codeEnum)
     */
    private R setSuccess(Boolean success) {
        this.success = success;
        return this;
    }

    private R setCode(Integer code) {
        this.code = code;
        return this;
    }

    private R setMsg(String msg) {
        this.msg = msg;
        return this;
    }

    private R setData(T data) {
        this.data = data;
        return this;
    }
}
