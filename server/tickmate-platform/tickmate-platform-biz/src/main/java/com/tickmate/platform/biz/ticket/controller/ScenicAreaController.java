package com.tickmate.platform.biz.ticket.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.http.R;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 景区基础信息接口（轻量：管理页下拉与前端展示用，M4）
 *
 * @author hguanchao
 */
@RestController
@RequestMapping("/api/scenic")
@RequiredArgsConstructor
public class ScenicAreaController {

    private final ScenicAreaMapper scenicAreaMapper;

    /**
     * 景区列表（在售景区，按名称排序）
     *
     * @return 景区列表
     */
    @GetMapping("/areas")
    public R<List<ScenicArea>> areas() {
        return R.data(scenicAreaMapper.selectList(Wrappers.<ScenicArea>lambdaQuery()
                .eq(ScenicArea::getStatus, 1)
                .orderByAsc(ScenicArea::getName)));
    }
}
