package com.tickmate.platform.biz.ticket.rag;

import lombok.Data;

import java.util.List;

/**
 * 政策文档解析结果（frontmatter + 切片前的章节列表）
 *
 * <p>通俗说明：rag-docs 下的一篇 markdown 解析成的中间结构——frontmatter 描述
 * 景区/文档类型/生效期/出处/版本，sections 是按条款切好的正文块。</p>
 *
 * @author hguanchao
 */
@Data
public class PolicyDocument {

    /** 景区编码（对应 ts_scenic_area.code，如 gugong） */
    private String scenicId;

    /** 文档类型 ticket_policy/booking_notice/refund_rule/faq/notice */
    private String docType;

    /** 文档标题 */
    private String title;

    /** 生效日期 yyyy-MM-dd */
    private String effectiveDate;

    /** 失效日期 yyyy-MM-dd，空表示长期有效 */
    private String expireDate;

    /** 出处 URL（强制），检索结果必须展示 */
    private String sourceUrl;

    /** 版本号（如 v2026.1） */
    private String version;

    /** 相对文档库的文件路径（调试定位用） */
    private String filePath;

    /** 按条款切好的章节列表 */
    private List<Section> sections;

    /**
     * 条款章节
     */
    @Data
    public static class Section {

        /** 所属标题（条款上文最近的标题行，无标题为空） */
        private String sectionTitle;

        /** 条款文本 */
        private String content;

        /** 在文档内的顺序号 */
        private int index;
    }
}
