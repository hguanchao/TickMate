package com.tickmate.platform.biz.ticket.service.impl;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.biz.ticket.service.IPromptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 提示词读取服务实现：classpath prompts/{name}.md 读取 + 缓存
 *
 * <p>通俗说明：MVP 阶段提示词全部来自 classpath 文件（可随代码走版本管理），
 * 读取一次后进程内缓存复用；后续如需在线编辑与版本发布，替换本实现的取数来源即可，
 * 调用方接口不变。</p>
 *
 * <p>在系统里的角色：ScenicTicketAgent 构建指令时调用 {@link #get(String)}。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
public class PromptServiceImpl implements IPromptService {

    /** classpath 模板内容缓存（key 为模板名） */
    private final Map<String, String> classpathCache = new ConcurrentHashMap<>();

    /**
     * 获取提示词模板
     *
     * @param name 模板名（不含 .md 后缀）
     * @return 提示词内容
     */
    @Override
    public String get(String name) {
        if (StrUtil.isBlank(name)) {
            throw new ServiceException("提示词模板名不能为空");
        }
        // classpath 模板内容不会变化，读取一次后缓存复用
        return classpathCache.computeIfAbsent(name, this::load);
    }

    /**
     * 从 classpath 的 prompts/{name}.md 加载模板
     *
     * @param name 模板名
     * @return 模板内容
     */
    private String load(String name) {
        ClassPathResource resource = new ClassPathResource("prompts/" + name + ".md");
        try {
            String content = resource.getContentAsString(StandardCharsets.UTF_8);
            log.debug("加载提示词模板：name={}, chars={}", name, content.length());
            return content;
        } catch (IOException e) {
            log.error("加载提示词模板失败：name={}", name, e);
            throw new ServiceException("提示词模板不存在：" + name);
        }
    }
}
