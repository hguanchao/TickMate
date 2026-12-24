package com.tickmate.platform.biz.ticket.eval.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.http.R;
import com.tickmate.platform.api.ticket.dto.EvalRunVO;
import com.tickmate.platform.biz.ticket.eval.service.IEvalRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * 评测报告接口（B 端：US-10 政策问答准确率与成本报表，M4）
 *
 * @author hguanchao
 */
@RestController
@RequestMapping("/api/eval")
@RequiredArgsConstructor
public class EvalController {

    private final IEvalRunService evalRunService;

    /**
     * 启动一轮评测（异步，立即返回 RUNNING 跑次，前端轮询 runs）
     *
     * @return 跑次
     */
    @PostMapping("/run")
    public R<EvalRunVO> startRun() {
        return R.data(evalRunService.startRun());
    }

    /**
     * 跑次分页
     *
     * @param page 页码
     * @param size 页大小
     * @return 分页
     */
    @GetMapping("/runs")
    public R<IPage<EvalRunVO>> runs(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return R.data(evalRunService.pageRuns(page, size));
    }

    /**
     * 跑次详情（含逐题结果）
     *
     * @param runNo 跑次编号
     * @return 跑次 VO
     */
    @GetMapping("/run/{runNo}")
    public R<EvalRunVO> detail(@PathVariable String runNo) {
        return R.data(evalRunService.detail(runNo));
    }

    /**
     * 导出 Markdown 报告（浏览器直接下载）
     *
     * @param runNo 跑次编号
     * @return Markdown 文件
     */
    @GetMapping("/run/{runNo}/export")
    public ResponseEntity<byte[]> export(@PathVariable String runNo) {
        String markdown = evalRunService.exportMarkdown(runNo);
        String fileName = "tickmate-eval-" + runNo + ".md";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(fileName, StandardCharsets.UTF_8))
                .contentType(MediaType.parseMediaType("text/markdown;charset=UTF-8"))
                .body(markdown.getBytes(StandardCharsets.UTF_8));
    }
}
