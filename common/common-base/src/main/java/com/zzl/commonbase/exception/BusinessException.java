package com.zzl.commonbase.exception;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.utils.R;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 业务异常。
 */
@Data
@NoArgsConstructor
public class BusinessException extends RuntimeException{
    private Integer code;

    public BusinessException(CodeEnum codeEnum) {
        super(codeEnum.getMsg());
        this.code = codeEnum.getCode();
    }
    public BusinessException(CodeEnum codeEnum, Object... slotParams) {
        super(String.format(codeEnum.getMsg(), slotParams));
        this.code = codeEnum.getCode();
    }
    /** 直接携带错误信息的业务异常（未指定 code 时按通用失败处理，保证 message 能透出到 R.msg） */
    public BusinessException(String message) {
        super(message);
        this.code = CodeEnum.FAIL.getCode();
    }
    public BusinessException(R r) {
        super(r.getMsg());
        this.code = r.getCode();
    }
}
