package com.ruoyi.fx67ll.dortmund.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOddsStatistic;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlan;

/**
 * 方案计划Mapper接口
 *
 * @author fx67ll
 * @date 2026-10-29
 */
public interface Fx67llDortmundPlanMapper {
    /**
     * 查询方案计划
     *
     * @param planId 方案计划主键
     * @return 方案计划
     */
    public Fx67llDortmundPlan selectFx67llDortmundPlanByPlanId(Long planId);

    /**
     * 聚合方案所关联全部回报组合的逐场倍率选择与赛果。
     *
     * @param planId 方案计划主键
     * @return 统计明细
     */
    public List<Fx67llDortmundOddsStatistic> selectOddsStatisticsByPlanId(Long planId);

    /**
     * 锁定方案计划行，供摘要刷新和方案编辑串行化使用。
     *
     * @param planId 方案计划主键
     * @return 方案计划
     */
    public Fx67llDortmundPlan selectFx67llDortmundPlanByPlanIdForUpdate(Long planId);

    /**
     * 查询方案计划列表
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 方案计划集合
     */
    public List<Fx67llDortmundPlan> selectFx67llDortmundPlanList(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 新增方案计划
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int insertFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 修改方案计划
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int updateFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 修改第1.5阶段方案计划业务字段
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int updateFx67llDortmundPlanPhase15(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 修改方案计划摘要
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int updateFx67llDortmundPlanSummary(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 按比赛主键标记关联方案计划摘要需要更新
     *
     * @param matchId 比赛主键
     * @return 结果
     */
    public int markSummaryUpdateByMatchId(Long matchId);

    /**
     * 按方案主键标记方案计划摘要需要更新
     *
     * @param planId 方案计划主键
     * @param updateBy 更新人用户名
     * @return 结果
     */
    public int markSummaryUpdateByPlanId(@Param("planId") Long planId, @Param("updateBy") String updateBy);

    /**
     * 删除方案计划
     *
     * @param planId 方案计划主键
     * @return 结果
     */
    public int deleteFx67llDortmundPlanByPlanId(Long planId);

    /**
     * 批量删除方案计划
     *
     * @param planIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteFx67llDortmundPlanByPlanIds(Long[] planIds);
}
