package com.tickmate.platform.biz.ticket.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 政策文档加载器单测：frontmatter 解析、条款切片、标题归属与非法文档跳过
 *
 * @author hguanchao
 */
class PolicyDocumentLoaderTest {

    private final PolicyDocumentLoader loader = new PolicyDocumentLoader();

    @TempDir
    Path tempDir;

    @Test
    void shouldParseFrontMatterAndSplitSections() throws IOException {
        Path file = tempDir.resolve("ticket-policy.md");
        Files.writeString(file, """
                ---
                scenic_id: gugong
                doc_type: ticket_policy
                title: 故宫购票政策
                effective_date: 2026-01-01
                expire_date:
                source_url: https://www.dpm.org.cn/home/tickets
                version: v2026.1
                ---

                ## 免票政策

                1.2米以下儿童免票，需成人带领。

                60周岁以上老人购优惠票30元。

                ## 预约规则

                门票提前7天预约。
                """);
        PolicyDocument document = loader.load(file);
        assertNotNull(document);
        assertEquals("gugong", document.getScenicId());
        assertEquals("ticket_policy", document.getDocType());
        assertEquals("2026-01-01", document.getEffectiveDate());
        assertEquals("", document.getExpireDate());
        assertEquals("v2026.1", document.getVersion());
        // 三个条款，标题归属各自 sectionTitle
        assertEquals(3, document.getSections().size());
        assertEquals("免票政策", document.getSections().get(0).getSectionTitle());
        assertTrue(document.getSections().get(0).getContent().contains("1.2米以下儿童免票"));
        assertEquals("预约规则", document.getSections().get(2).getSectionTitle());
        assertEquals(0, document.getSections().get(0).getIndex());
        assertEquals(2, document.getSections().get(2).getIndex());
    }

    @Test
    void shouldSplitOversizedSectionBySentence() throws IOException {
        String longClause = "这是一条很长的政策条款。" .repeat(60);
        Path file = tempDir.resolve("long.md");
        Files.writeString(file, "---\nscenic_id: gugong\ntitle: 测试\n---\n\n" + longClause);
        PolicyDocument document = loader.load(file);
        assertNotNull(document);
        // 超长条款按句切分为多个片段
        assertTrue(document.getSections().size() > 1);
    }

    @Test
    void shouldSkipDocumentWithoutFrontMatter() throws IOException {
        Path file = tempDir.resolve("plain.md");
        Files.writeString(file, "没有 frontmatter 的普通文本");
        assertNull(loader.load(file));
    }

    @Test
    void scanShouldIgnoreNonMarkdownFiles() throws IOException {
        Path scenicDir = tempDir.resolve("gugong");
        Files.createDirectories(scenicDir);
        Files.writeString(scenicDir.resolve("ticket.md"), "---\nscenic_id: gugong\ntitle: 测试\n---\n\n正文。");
        Files.writeString(scenicDir.resolve("notes.txt"), "忽略我");
        List<Path> files = loader.scan(tempDir);
        assertEquals(1, files.size());
        assertTrue(files.get(0).getFileName().toString().endsWith(".md"));
    }
}
