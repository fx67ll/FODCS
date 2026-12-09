package com.ruoyi.fx67ll.dortmund.service;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOverviewStatistic;

/**
 * Dortmund 模块总览统计Service接口。
 *
 * @author fx67ll
 * @date 2026-12-09
 */
public interface IFx67llDortmundOverviewService {
    /**
     * 查询当前数据范围内的总览统计与最近批次。
     *
     * @return 总览统计
     */
    public Fx67llDortmundOverviewStatistic selectOverviewStatistics();
}