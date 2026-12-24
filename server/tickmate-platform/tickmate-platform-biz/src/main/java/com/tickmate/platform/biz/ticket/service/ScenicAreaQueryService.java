package com.tickmate.platform.biz.ticket.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.api.ticket.dto.ScenicAreaVO;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 景区基础信息查询。
 */
@Service
@RequiredArgsConstructor
public class ScenicAreaQueryService {

    private final ScenicAreaMapper scenicAreaMapper;

    public List<ScenicAreaVO> listEnabled() {
        return scenicAreaMapper.selectList(Wrappers.<ScenicArea>lambdaQuery()
                .eq(ScenicArea::getStatus, 1)
                .orderByAsc(ScenicArea::getName))
                .stream()
                .map(this::toVO)
                .toList();
    }

    private ScenicAreaVO toVO(ScenicArea area) {
        ScenicAreaVO vo = new ScenicAreaVO();
        vo.setId(area.getId());
        vo.setCode(area.getCode());
        vo.setName(area.getName());
        vo.setCity(area.getCity());
        vo.setLevel(area.getLevel());
        vo.setAddress(area.getAddress());
        vo.setOpenTimeDesc(area.getOpenTimeDesc());
        return vo;
    }
}
