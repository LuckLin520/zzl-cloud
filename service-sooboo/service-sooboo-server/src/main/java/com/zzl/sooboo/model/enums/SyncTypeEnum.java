package com.zzl.sooboo.model.enums;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@AllArgsConstructor
@Getter
public enum SyncTypeEnum implements IEnum<Integer> {
    DATA_SOURCE(0, "数据源"),
    SCRIPT(1, "查询脚本");

//    @JsonValue
    private Integer value;
    private String description;

//    @JsonCreator
    public static SyncTypeEnum fromValue(Integer value) {
        return Arrays.stream(values()).filter(v->v.getValue().equals(value)).findAny().orElse(null);
    }
}
