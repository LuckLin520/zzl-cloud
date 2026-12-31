package com.zzl.commonapp.config.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.zzl.commonbase.constant.DateFormatConst;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

//@Configuration
public class LocalDateTimeConfig {
    //LocalDateTime Converter, RequestParam和PathVariable需要配置
    @Bean
    public Converter<String, LocalDate> localDateConverter() {
        return new Converter<String, LocalDate>() {
            @Override
            public LocalDate convert(String source) {
                return LocalDate.parse(source, DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY));
            }
        };
    }
    @Bean
    public Converter<String, LocalTime> localTimeConverter() {
        return new Converter<String, LocalTime>() {
            @Override
            public LocalTime convert(String source) {
                return LocalTime.parse(source, DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE_SECOND));
            }
        };
    }
    @Bean
    public Converter<String, LocalDateTime> localDateTimeConverter() {
        return new Converter<String, LocalDateTime>() {
            @Override
            public LocalDateTime convert(String source) {
                return LocalDateTime.parse(source, DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY_HOUR_MINUTE_SECOND));
            }
        };
    }


    /**
     * LocalDateTime JSON序列化
     *
     * @return {@link JavaTimeModule}
     */
    public static JavaTimeModule getJavaTimeModule() {
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)));
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY)));
        javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE_SECOND)));
        javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)));
        javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DateTimeFormatter.ofPattern(DateFormatConst.YEAR_MONTH_DAY)));
        javaTimeModule.addDeserializer(LocalTime.class, localTimeJsonDeserializer());
        return javaTimeModule;
    }
    private static JsonDeserializer<LocalTime> localTimeJsonDeserializer() {
        return new JsonDeserializer<LocalTime>() {
            @Override
            public LocalTime deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
                String timeString = jsonParser.getText();
                if (timeString.length() == 5) {
                    // 解析只包含时分的字符串，例如 "09:30"
                    return LocalTime.parse(timeString, DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE));
                }
                return LocalTime.parse(timeString, DateTimeFormatter.ofPattern(DateFormatConst.HOUR_MINUTE_SECOND));
            }
        };
    }

}

