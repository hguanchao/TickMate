package com.tickmate.common.core.config;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.SpringUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * 核心工具自动配置
 *
 * @author hguanchao
 */
@AutoConfiguration
@Import({SpringUtil.class, JsonUtil.class})
public class CoreAutoConfiguration {
}
