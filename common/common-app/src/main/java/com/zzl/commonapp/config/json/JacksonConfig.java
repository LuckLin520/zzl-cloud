package com.zzl.commonapp.config.json;

import com.zzl.commonbase.constant.DateFormatConst;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.ext.javatime.deser.LocalDateDeserializer;
import tools.jackson.databind.ext.javatime.deser.LocalDateTimeDeserializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalTimeSerializer;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;
import tools.jackson.databind.type.LogicalType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 全局 Jackson（Jackson 3）序列化配置
 *
 * @author Lucklin
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY_HOUR_MINUTE_SECOND);
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY);
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE_SECOND);
    private static final DateTimeFormatter TIME_MINUTE_FORMATTER =
            DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE);

    @Bean
    public JsonMapperBuilderCustomizer jsonCustomizer() {
        return builder -> {
            // 1. Long 转 String（避免前端精度丢失）+ LocalDateTime/LocalDate/LocalTime 格式化
            SimpleModule simpleModule = new SimpleModule();
            // 包装类 Long 转 String
            simpleModule.addSerializer(Long.class, ToStringSerializer.instance);
            // 基本数据类型 long 转 String
            simpleModule.addSerializer(Long.TYPE, ToStringSerializer.instance);

            // LocalDateTime / LocalDate / LocalTime 序列化与反序列化格式
            simpleModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME_FORMATTER));
            simpleModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME_FORMATTER));
            simpleModule.addSerializer(LocalDate.class, new LocalDateSerializer(DATE_FORMATTER));
            simpleModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DATE_FORMATTER));
            simpleModule.addSerializer(LocalTime.class, new LocalTimeSerializer(TIME_FORMATTER));
            // LocalTime 反序列化兼容 "HH:mm" 与 "HH:mm:ss"
            simpleModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(TIME_FORMATTER, TIME_MINUTE_FORMATTER));

            builder.addModule(simpleModule);

            // 2. 允许枚举类型接收空字符串转为 null
            builder.withCoercionConfig(LogicalType.Enum, config ->
                    config.setCoercion(CoercionInputShape.EmptyString, CoercionAction.AsNull));
        };
    }

    /**
     * LocalTime 反序列化器：兼容 "HH:mm" 与 "HH:mm:ss" 两种格式
     */
    private static final class LocalTimeDeserializer extends ValueDeserializer<LocalTime> {
        private final DateTimeFormatter fullFormatter;
        private final DateTimeFormatter minuteFormatter;

        LocalTimeDeserializer(DateTimeFormatter fullFormatter, DateTimeFormatter minuteFormatter) {
            this.fullFormatter = fullFormatter;
            this.minuteFormatter = minuteFormatter;
        }

        @Override
        public LocalTime deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws JacksonException {
            String text = jsonParser.getString();
            if (text == null || text.isEmpty()) {
                return null;
            }
            // 仅含时分（如 "09:30"），用 HH:mm 解析；否则按 HH:mm:ss 解析
            if (text.length() == 5) {
                return LocalTime.parse(text, minuteFormatter);
            }
            return LocalTime.parse(text, fullFormatter);
        }
    }

}
