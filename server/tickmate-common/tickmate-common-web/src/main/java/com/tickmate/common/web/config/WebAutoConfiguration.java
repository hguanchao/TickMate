package com.tickmate.common.web.config;

import com.tickmate.common.web.aspect.RequestLogAspect;
import com.tickmate.common.web.filter.ExecutionContextFilter;
import com.tickmate.common.web.handler.ExceptionAdviceHandler;
import com.tickmate.common.web.utils.WebUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;

/**
 * Web层自动配置
 *
 * @author hguanchao
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import({ExceptionAdviceHandler.class, WebUtil.class, RequestLogAspect.class, ExecutionContextFilter.class})
public class WebAutoConfiguration {
}
