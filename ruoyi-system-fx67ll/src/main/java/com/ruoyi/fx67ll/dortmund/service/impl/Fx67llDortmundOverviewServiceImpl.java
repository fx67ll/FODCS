package com.ruoyi.fx67ll.dortmund.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOverviewBatch;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOverviewStatistic;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundOverviewMapper;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundOverviewService;
import com.ruoyi.fx67ll.dortmund.support.DortmundDataScope;

/**
 * Dortmund 模块总览统计Service业务层处理。
 *
 * @author fx67ll
 * @date 2026-12-09
 */
@Service
public class Fx67llDortmundOverviewServiceImpl implements IFx67llDortmundOverviewService {
    /** 总览页最近批次展示条数。 */
    private static final int RECENT_BATCH_LIMIT = 6;

    /** 百分比统一保留两位小数。 */
    private static final int RATE_SCALE = 2;

    @Autowired
    private Fx67llDortmundOverviewMapper fx67llDortmundOverviewMapper;

    /**
     * 查询当前数据范围内的总览统计与最近批次。
     * <p>普通用户只聚合本人数据；具备全部数据范围的角色按全局口径聚合。</p>
     */
    @Override
    public Fx67llDortmundOverviewStatistic selectOverviewStatistics() {
        Long ownerUserId = DortmundDataScope.ownerFilterForCurrentUser();
        Fx67llDortmundOverviewStatistic statistic =
                fx67llDortmundOverviewMapper.selectOverviewStatistics(ownerUserId);
        if (statistic == null) {
            statistic = new Fx67llDortmundOverviewStatistic();
        }
        normalizeTotals(statistic);
        statistic.setExactHitRate(calculateRate(
                statistic.getExactHitCombinationTotal(), statistic.getEvaluatedCombinationTotal()));
        statistic.setSelectionHitRate(calculateRate(
                statistic.getHitSelectionTotal(), statistic.getEvaluatedSelectionTotal()));
        statistic.setPlanActualProfitRate(calculateRate(
                statistic.getPlanActualProfitTotal(), statistic.getPlanActualPrincipalTotal()));
        if (statistic.getAverageBatchDurationSeconds() == null) {
            statistic.setAverageBatchDurationSeconds(0D);
        }

        List<Fx67llDortmundOverviewBatch> recentBatches =
                fx67llDortmundOverviewMapper.selectRecentReturnBatches(ownerUserId, RECENT_BATCH_LIMIT);
        statistic.setRecentBatches(recentBatches == null
                ? Collections.<Fx67llDortmundOverviewBatch>emptyList() : recentBatches);
        return statistic;
    }

    /**
     * 将SQL空值统一归一为0，保证前端始终能渲染数值卡片。
     */
    private void normalizeTotals(Fx67llDortmundOverviewStatistic statistic) {
        statistic.setPlanTotal(safeLong(statistic.getPlanTotal()));
        statistic.setActualRecordedPlanTotal(safeLong(statistic.getActualRecordedPlanTotal()));
        statistic.setSummaryPendingPlanTotal(safeLong(statistic.getSummaryPendingPlanTotal()));
        statistic.setLinkedCombinationTotal(safeLong(statistic.getLinkedCombinationTotal()));
        statistic.setPlanActualPrincipalTotal(safeDecimal(statistic.getPlanActualPrincipalTotal()));
        statistic.setPlanActualReturnTotal(safeDecimal(statistic.getPlanActualReturnTotal()));
        statistic.setPlanActualProfitTotal(safeDecimal(statistic.getPlanActualProfitTotal()));
        statistic.setAdoptedAiTotal(safeLong(statistic.getAdoptedAiTotal()));
        statistic.setEvaluatedCombinationTotal(safeLong(statistic.getEvaluatedCombinationTotal()));
        statistic.setExactHitCombinationTotal(safeLong(statistic.getExactHitCombinationTotal()));
        statistic.setEvaluatedSelectionTotal(safeLong(statistic.getEvaluatedSelectionTotal()));
        statistic.setHitSelectionTotal(safeLong(statistic.getHitSelectionTotal()));
        statistic.setVerifiedAiTotal(safeLong(statistic.getVerifiedAiTotal()));
        statistic.setFailedVerificationAiTotal(safeLong(statistic.getFailedVerificationAiTotal()));
        statistic.setUnverifiedAiTotal(safeLong(statistic.getUnverifiedAiTotal()));
        statistic.setMatchTotal(safeLong(statistic.getMatchTotal()));
        statistic.setEvaluatedMatchTotal(safeLong(statistic.getEvaluatedMatchTotal()));
        statistic.setPendingMatchResultTotal(safeLong(statistic.getPendingMatchResultTotal()));
        statistic.setActiveOddsMatchTotal(safeLong(statistic.getActiveOddsMatchTotal()));
        statistic.setBatchTotal(safeLong(statistic.getBatchTotal()));
        statistic.setProcessingBatchTotal(safeLong(statistic.getProcessingBatchTotal()));
        statistic.setSuccessBatchTotal(safeLong(statistic.getSuccessBatchTotal()));
        statistic.setFailedBatchTotal(safeLong(statistic.getFailedBatchTotal()));
        statistic.setManualPendingBatchTotal(safeLong(statistic.getManualPendingBatchTotal()));
        statistic.setRecent24hBatchTotal(safeLong(statistic.getRecent24hBatchTotal()));
    }

    /**
     * 计算百分比；分母为空或小于等于0时返回0，避免除零和无样本时的误导性数值。
     */
    private BigDecimal calculateRate(Long numerator, Long denominator) {
        if (numerator == null || denominator == null || denominator.longValue() <= 0L) {
            return BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(numerator.longValue())
                .multiply(BigDecimal.valueOf(100L))
                .divide(BigDecimal.valueOf(denominator.longValue()), RATE_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRate(BigDecimal numerator, BigDecimal denominator) {
        if (numerator == null || denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        return numerator.multiply(BigDecimal.valueOf(100L))
                .divide(denominator, RATE_SCALE, RoundingMode.HALF_UP);
    }

    private Long safeLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal safeDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}