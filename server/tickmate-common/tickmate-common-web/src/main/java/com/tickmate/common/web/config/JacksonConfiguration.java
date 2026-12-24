package com.tickmate.common.web.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

/**
 * Jackson配置类（Jackson 3）
 *
 * @author hguanchao
 */
@AutoConfiguration(before = JacksonAutoConfiguration.class)
public class JacksonConfiguration {

    /**
     * 全局序列化模块：把 Long 与 BigDecimal 序列化为字符串，避免前端 JS 大数精度丢失
     *
     * @return SimpleModule 序列化模块
     */
    @Bean
    public SimpleModule simpleModule() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        module.addSerializer(BigDecimal.class, ToStringSerializer.instance);
        return module;
    }

    /**
     * JsonMapper 定制：注册长整型转字符串模块，放宽单引号等解析限制并忽略未知字段
     *
     * @param module 序列化模块
     * @return JsonMapper 构建定制器
     */
    @Bean
    @ConditionalOnMissingBean(JsonMapperBuilderCustomizer.class)
    public JsonMapperBuilderCustomizer jsonMapperBuilderCustomizer(@Qualifier("simpleModule") SimpleModule module) {
        return builder -> builder
                .addModule(module)
                .enable(JsonReadFeature.ALLOW_SINGLE_QUOTES,
                        JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS,
                        JsonReadFeature.ALLOW_BACKSLASH_ESCAPING_ANY_CHARACTER)
                .enable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }
}
