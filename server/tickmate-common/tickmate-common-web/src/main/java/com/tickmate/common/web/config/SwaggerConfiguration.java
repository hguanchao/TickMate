package com.tickmate.common.web.config;

import com.tickmate.common.web.config.props.SwaggerProperties;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 接口文档配置类（Springdoc）
 *
 * @author hguanchao
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
@EnableConfigurationProperties(SwaggerProperties.class)
@ConditionalOnBooleanProperty(prefix = "springdoc.api-docs", name = "enabled", matchIfMissing = true)
public class SwaggerConfiguration {

    /**
     * 构建 OpenAPI 文档元信息（标题、描述、版本、联系人与许可证）
     *
     * @param properties Swagger 配置属性
     * @return OpenAPI 文档对象
     */
    @Bean
    public OpenAPI openApi(SwaggerProperties properties) {
        SwaggerProperties.Contact contact = properties.getContact();
        Contact apiContact = new Contact();
        if (contact != null) {
            apiContact.name(contact.getName()).email(contact.getEmail()).url(contact.getUrl());
        }
        return new OpenAPI()
                .info(new Info()
                        .title(properties.getTitle())
                        .description(properties.getDescription())
                        .version(properties.getVersion())
                        .contact(apiContact)
                        .license(new License().name(properties.getLicense()).url(properties.getLicenseUrl())));
    }
}
