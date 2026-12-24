package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.common.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 政策文档加载器：扫描文档库目录，解析 frontmatter 并按条款切分章节
 *
 * <p>通俗说明：rag-docs 下按景区分目录放 markdown（frontmatter 规范见需求文档 6.2），
 * 本类把它们读成 {@link PolicyDocument}——frontmatter 提取元数据，正文按空行分段、
 * 标题行归属 sectionTitle，一个条款一个 Section。</p>
 *
 * <p>在系统里的角色：PolicyVectorStoreManager 重建向量库时调用；解析失败的单篇文档
 * 跳过并告警，不阻断整库重建。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
public class PolicyDocumentLoader {

    /** frontmatter 分隔符 */
    private static final String FRONT_MATTER_DELIMITER = "---";

    /** 单条款最大长度（超出按句切分） */
    private static final int MAX_SECTION_LENGTH = 600;

    /**
     * 扫描文档库目录下的全部 markdown 文件
     *
     * @param docsPath 文档库根目录
     * @return 文件路径列表（目录不存在返回空列表）
     */
    public List<Path> scan(Path docsPath) {
        if (docsPath == null || !Files.isDirectory(docsPath)) {
            log.warn("政策文档库目录不存在：{}", docsPath);
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(docsPath)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".md"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.error("扫描政策文档库失败：{}", docsPath, e);
            return List.of();
        }
    }

    /**
     * 解析单篇政策文档
     *
     * @param file markdown 文件
     * @return 解析结果；frontmatter 非法或无正文返回 null（调用方跳过）
     */
    public PolicyDocument load(Path file) {
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, Object> frontMatter = parseFrontMatter(content);
            if (frontMatter == null) {
                log.warn("政策文档缺少 frontmatter，已跳过：{}", file);
                return null;
            }
            PolicyDocument document = new PolicyDocument();
            document.setScenicId(text(frontMatter.get("scenic_id")));
            document.setDocType(text(frontMatter.get("doc_type")));
            document.setTitle(text(frontMatter.get("title")));
            document.setEffectiveDate(text(frontMatter.get("effective_date")));
            document.setExpireDate(text(frontMatter.get("expire_date")));
            document.setSourceUrl(text(frontMatter.get("source_url")));
            document.setVersion(text(frontMatter.get("version")));
            document.setFilePath(file.toString());
            if (StrUtil.isBlank(document.getScenicId()) || StrUtil.isBlank(document.getTitle())) {
                log.warn("政策文档 frontmatter 缺少 scenic_id 或 title，已跳过：{}", file);
                return null;
            }
            document.setSections(splitSections(bodyOf(content), document.getTitle()));
            return document;
        } catch (IOException e) {
            log.error("读取政策文档失败：{}", file, e);
            return null;
        }
    }

    /**
     * 解析 frontmatter 块（首个 --- 与第二个 --- 之间的 YAML）
     *
     * @param content 文件全文
     * @return 键值对，缺失或格式非法返回 null
     */
    private Map<String, Object> parseFrontMatter(String content) {
        String normalized = content.strip();
        if (!normalized.startsWith(FRONT_MATTER_DELIMITER)) {
            return null;
        }
        int end = normalized.indexOf(FRONT_MATTER_DELIMITER, FRONT_MATTER_DELIMITER.length());
        if (end < 0) {
            return null;
        }
        String yamlBlock = normalized.substring(FRONT_MATTER_DELIMITER.length(), end);
        try {
            Map<String, Object> map = new Yaml().load(yamlBlock);
            return map == null ? null : map;
        } catch (RuntimeException e) {
            log.warn("frontmatter 解析失败：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 提取 frontmatter 之后的正文
     *
     * @param content 文件全文
     * @return 正文文本
     */
    private String bodyOf(String content) {
        String normalized = content.strip();
        int end = normalized.indexOf(FRONT_MATTER_DELIMITER, FRONT_MATTER_DELIMITER.length());
        return end < 0 ? normalized : normalized.substring(end + FRONT_MATTER_DELIMITER.length()).strip();
    }

    /**
     * 正文按条款切分：空行分段，标题行归属下文 sectionTitle；超长段按句再切
     *
     * @param body    正文
     * @param docTitle 文档标题（无标题行时的兜底 sectionTitle）
     * @return 章节列表
     */
    private List<PolicyDocument.Section> splitSections(String body, String docTitle) {
        List<PolicyDocument.Section> sections = new ArrayList<>();
        String currentTitle = docTitle;
        int index = 0;
        for (String block : body.split("\\n\\s*\\n")) {
            String trimmed = block.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            // 标题行（# 开头）：更新当前标题，不作为条款内容
            if (trimmed.startsWith("#")) {
                currentTitle = trimmed.replaceAll("^#+\\s*", "").strip();
                continue;
            }
            for (String piece : splitLongBlock(trimmed)) {
                PolicyDocument.Section section = new PolicyDocument.Section();
                section.setSectionTitle(currentTitle);
                section.setContent(piece.strip());
                section.setIndex(index++);
                sections.add(section);
            }
        }
        return sections;
    }

    /**
     * 将数据库中的政策正文按同一规则切成章节。
     */
    public List<PolicyDocument.Section> splitContent(String body, String docTitle) {
        return splitSections(body == null ? "" : body, docTitle);
    }

    /**
     * 超长段按句切分为多个条款
     *
     * @param block 段落
     * @return 条款文本列表
     */
    private List<String> splitLongBlock(String block) {
        if (block.length() <= MAX_SECTION_LENGTH) {
            return List.of(block);
        }
        List<String> pieces = new ArrayList<>();
        String[] sentences = block.split("(?<=[。；;！？])");
        StringBuilder buffer = new StringBuilder();
        for (String sentence : sentences) {
            if (buffer.length() + sentence.length() > MAX_SECTION_LENGTH && !buffer.isEmpty()) {
                pieces.add(buffer.toString());
                buffer.setLength(0);
            }
            buffer.append(sentence);
        }
        if (!buffer.isEmpty()) {
            pieces.add(buffer.toString());
        }
        return pieces;
    }

    /**
     * 取 frontmatter 值的文本形式
     *
     * <p>SnakeYAML 会把 ISO 日期自动推断为 java.util.Date，这里统一格式化回
     * yyyy-MM-dd 字符串，保证指纹与检索元数据稳定。</p>
     *
     * @param value 原始值
     * @return 字符串，null 转空串
     */
    private String text(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof java.util.Date date) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd").format(date);
        }
        return String.valueOf(value).strip();
    }
}
