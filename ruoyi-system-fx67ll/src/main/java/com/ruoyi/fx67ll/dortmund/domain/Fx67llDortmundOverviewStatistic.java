package com.ruoyi.fx67ll.dortmund.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Dortmund 模块总览统计对象。
 * <p>所有指标均由现有业务表只读聚合，不新增统计表或统计字段；
 * 用户维度沿用 Dortmund 统一数据范围，仅在查询层收窄，不改写业务数据。</p>
 *
 * @author fx67ll
 * @date 2026-12-09
 */
public class Fx67llDortmundOverviewStatistic {
    /** 统计生成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date generatedAt;

    /** 方案计划总数 */
    private Long planTotal;

    /** 已登记实际口径的方案数 */
    private Long actualRecordedPlanTotal;

    /** 方案摘要待刷新数 */
    private Long summaryPendingPlanTotal;

    /** 方案关联回报组合总数 */
    private Long linkedCombinationTotal;

    /** 方案实际本金合计 */
    private BigDecimal planActualPrincipalTotal;

    /** 方案实际回报合计 */
    private BigDecimal planActualReturnTotal;

    /** 方案实际收益合计 */
    private BigDecimal planActualProfitTotal;

    /** 方案实际收益率（百分比） */
    private BigDecimal planActualProfitRate;

    /** 已采用AI回报组合总数 */
    private Long adoptedAiTotal;

    /** 全部关联比赛均已有赛果的已采用AI组合数 */
    private Long evaluatedCombinationTotal;

    /** 全部选择的比赛倍率结果均命中的已采用AI组合数 */
    private Long exactHitCombinationTotal;

    /** 已采用AI组合整组命中率（百分比） */
    private BigDecimal exactHitRate;

    /** 已具备赛果的AI组合选择数 */
    private Long evaluatedSelectionTotal;

    /** 命中的AI组合选择数 */
    private Long hitSelectionTotal;

    /** 已采用AI组合单场选择命中率（百分比） */
    private BigDecimal selectionHitRate;

    /** 已采用AI组合中核验达成的数量 */
    private Long verifiedAiTotal;

    /** 已采用AI组合中核验未达成的数量 */
    private Long failedVerificationAiTotal;

    /** 已采用AI组合中尚未核验的数量 */
    private Long unverifiedAiTotal;

    /** 比赛总数 */
    private Long matchTotal;

    /** 已登记倍率赛果的比赛数 */
    private Long evaluatedMatchTotal;

    /** 尚未登记倍率赛果的比赛数 */
    private Long pendingMatchResultTotal;

    /** 拥有有效倍率版本的比赛数 */
    private Long activeOddsMatchTotal;

    /** 通用回报组合批次总数（排除方案手动补充隐藏批次） */
    private Long batchTotal;

    /** 处理中批次总数 */
    private Long processingBatchTotal;

    /** 成功批次总数 */
    private Long successBatchTotal;

    /** 失败批次总数 */
    private Long failedBatchTotal;

    /** 待人工导入批次总数 */
    private Long manualPendingBatchTotal;

    /** 最近24小时受理批次总数 */
    private Long recent24hBatchTotal;

    /** 已完成批次平均耗时（秒，含排队时间） */
    private Double averageBatchDurationSeconds;

    /** 最近批次摘要 */
    private List<Fx67llDortmundOverviewBatch> recentBatches = new ArrayList<>();

    public Date getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(Date generatedAt) {
        this.generatedAt = generatedAt;
    }

    public Long getPlanTotal() {
        return planTotal;
    }

    public void setPlanTotal(Long planTotal) {
        this.planTotal = planTotal;
    }

    public Long getActualRecordedPlanTotal() {
        return actualRecordedPlanTotal;
    }

    public void setActualRecordedPlanTotal(Long actualRecordedPlanTotal) {
        this.actualRecordedPlanTotal = actualRecordedPlanTotal;
    }

    public Long getSummaryPendingPlanTotal() {
        return summaryPendingPlanTotal;
    }

    public void setSummaryPendingPlanTotal(Long summaryPendingPlanTotal) {
        this.summaryPendingPlanTotal = summaryPendingPlanTotal;
    }

    public Long getLinkedCombinationTotal() {
        return linkedCombinationTotal;
    }

    public void setLinkedCombinationTotal(Long linkedCombinationTotal) {
        this.linkedCombinationTotal = linkedCombinationTotal;
    }

    public BigDecimal getPlanActualPrincipalTotal() {
        return planActualPrincipalTotal;
    }

    public void setPlanActualPrincipalTotal(BigDecimal planActualPrincipalTotal) {
        this.planActualPrincipalTotal = planActualPrincipalTotal;
    }

    public BigDecimal getPlanActualReturnTotal() {
        return planActualReturnTotal;
    }

    public void setPlanActualReturnTotal(BigDecimal planActualReturnTotal) {
        this.planActualReturnTotal = planActualReturnTotal;
    }

    public BigDecimal getPlanActualProfitTotal() {
        return planActualProfitTotal;
    }

    public void setPlanActualProfitTotal(BigDecimal planActualProfitTotal) {
        this.planActualProfitTotal = planActualProfitTotal;
    }

    public BigDecimal getPlanActualProfitRate() {
        return planActualProfitRate;
    }

    public void setPlanActualProfitRate(BigDecimal planActualProfitRate) {
        this.planActualProfitRate = planActualProfitRate;
    }

    public Long getAdoptedAiTotal() {
        return adoptedAiTotal;
    }

    public void setAdoptedAiTotal(Long adoptedAiTotal) {
        this.adoptedAiTotal = adoptedAiTotal;
    }

    public Long getEvaluatedCombinationTotal() {
        return evaluatedCombinationTotal;
    }

    public void setEvaluatedCombinationTotal(Long evaluatedCombinationTotal) {
        this.evaluatedCombinationTotal = evaluatedCombinationTotal;
    }

    public Long getExactHitCombinationTotal() {
        return exactHitCombinationTotal;
    }

    public void setExactHitCombinationTotal(Long exactHitCombinationTotal) {
        this.exactHitCombinationTotal = exactHitCombinationTotal;
    }

    public BigDecimal getExactHitRate() {
        return exactHitRate;
    }

    public void setExactHitRate(BigDecimal exactHitRate) {
        this.exactHitRate = exactHitRate;
    }

    public Long getEvaluatedSelectionTotal() {
        return evaluatedSelectionTotal;
    }

    public void setEvaluatedSelectionTotal(Long evaluatedSelectionTotal) {
        this.evaluatedSelectionTotal = evaluatedSelectionTotal;
    }

    public Long getHitSelectionTotal() {
        return hitSelectionTotal;
    }

    public void setHitSelectionTotal(Long hitSelectionTotal) {
        this.hitSelectionTotal = hitSelectionTotal;
    }

    public BigDecimal getSelectionHitRate() {
        return selectionHitRate;
    }

    public void setSelectionHitRate(BigDecimal selectionHitRate) {
        this.selectionHitRate = selectionHitRate;
    }

    public Long getVerifiedAiTotal() {
        return verifiedAiTotal;
    }

    public void setVerifiedAiTotal(Long verifiedAiTotal) {
        this.verifiedAiTotal = verifiedAiTotal;
    }

    public Long getFailedVerificationAiTotal() {
        return failedVerificationAiTotal;
    }

    public void setFailedVerificationAiTotal(Long failedVerificationAiTotal) {
        this.failedVerificationAiTotal = failedVerificationAiTotal;
    }

    public Long getUnverifiedAiTotal() {
        return unverifiedAiTotal;
    }

    public void setUnverifiedAiTotal(Long unverifiedAiTotal) {
        this.unverifiedAiTotal = unverifiedAiTotal;
    }

    public Long getMatchTotal() {
        return matchTotal;
    }

    public void setMatchTotal(Long matchTotal) {
        this.matchTotal = matchTotal;
    }

    public Long getEvaluatedMatchTotal() {
        return evaluatedMatchTotal;
    }

    public void setEvaluatedMatchTotal(Long evaluatedMatchTotal) {
        this.evaluatedMatchTotal = evaluatedMatchTotal;
    }

    public Long getPendingMatchResultTotal() {
        return pendingMatchResultTotal;
    }

    public void setPendingMatchResultTotal(Long pendingMatchResultTotal) {
        this.pendingMatchResultTotal = pendingMatchResultTotal;
    }

    public Long getActiveOddsMatchTotal() {
        return activeOddsMatchTotal;
    }

    public void setActiveOddsMatchTotal(Long activeOddsMatchTotal) {
        this.activeOddsMatchTotal = activeOddsMatchTotal;
    }

    public Long getBatchTotal() {
        return batchTotal;
    }

    public void setBatchTotal(Long batchTotal) {
        this.batchTotal = batchTotal;
    }

    public Long getProcessingBatchTotal() {
        return processingBatchTotal;
    }

    public void setProcessingBatchTotal(Long processingBatchTotal) {
        this.processingBatchTotal = processingBatchTotal;
    }

    public Long getSuccessBatchTotal() {
        return successBatchTotal;
    }

    public void setSuccessBatchTotal(Long successBatchTotal) {
        this.successBatchTotal = successBatchTotal;
    }

    public Long getFailedBatchTotal() {
        return failedBatchTotal;
    }

    public void setFailedBatchTotal(Long failedBatchTotal) {
        this.failedBatchTotal = failedBatchTotal;
    }

    public Long getManualPendingBatchTotal() {
        return manualPendingBatchTotal;
    }

    public void setManualPendingBatchTotal(Long manualPendingBatchTotal) {
        this.manualPendingBatchTotal = manualPendingBatchTotal;
    }

    public Long getRecent24hBatchTotal() {
        return recent24hBatchTotal;
    }

    public void setRecent24hBatchTotal(Long recent24hBatchTotal) {
        this.recent24hBatchTotal = recent24hBatchTotal;
    }

    public Double getAverageBatchDurationSeconds() {
        return averageBatchDurationSeconds;
    }

    public void setAverageBatchDurationSeconds(Double averageBatchDurationSeconds) {
        this.averageBatchDurationSeconds = averageBatchDurationSeconds;
    }

    public List<Fx67llDortmundOverviewBatch> getRecentBatches() {
        return recentBatches;
    }

    public void setRecentBatches(List<Fx67llDortmundOverviewBatch> recentBatches) {
        this.recentBatches = recentBatches;
    }
}