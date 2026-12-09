package com.ruoyi.fx67ll.dortmund.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOverviewBatch;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOverviewStatistic;

/**
 * Dortmund 模块总览统计Mapper接口。
 *
 * @author fx67ll
 * @date 2026-12-09
 */
public interface Fx67llDortmundOverviewMapper {
    /**
     * 聚合总览统计指标。
     *
     * @param ownerUserId 当前用户主键；为空表示全部数据范围
     * @return 总览统计
     */
    public Fx67llDortmundOverviewStatistic selectOverviewStatistics(@Param("ownerUserId") Long ownerUserId);

    /**
     * 查询最近回报组合批次摘要。
     *
     * @param ownerUserId 当前用户主键；为空表示全部数据范围
     * @param limit 返回条数
     * @return 最近批次
     */
    public List<Fx67llDortmundOverviewBatch> selectRecentReturnBatches(
            @Param("ownerUserId") Long ownerUserId, @Param("limit") Integer limit);
}