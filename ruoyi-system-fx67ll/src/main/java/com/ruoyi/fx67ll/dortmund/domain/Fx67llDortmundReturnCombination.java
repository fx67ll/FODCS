package com.ruoyi.fx67ll.dortmund.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 回报组合对象 fx67ll_dortmund_return_combination
 *
 * @author fx67ll
 * @date 2026-11-09
 */
public class Fx67llDortmundReturnCombination extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 回报组合主键 */
    private Long combinationId;

    /** 生成批次主键 */
    private Long generationId;

    /** 生成批次编码 */
    private String generationCode;

    /** 生成模式 */
    private String generationMode;

    /** 生成批次状态 */
    private String generationStatus;

    /** 生成批次结果来源（A 自动AI，M 人工AI，L 手动补充模式），用于详情页选择对应展示模板 */
    private String resultSource;

    /** 查询关键字：组合编码或标题（非表列） */
    private String keyword;

    /** 查询条件：关联比赛主键（非表列） */
    private Long matchId;

    /** 回报组合编码 */
    private String combinationCode;

    /** 回报组合标题 */
    private String combinationTitle;

    /** 回报组合理由 */
    private String combinationReason;

    /** 组合倍率 */
    private BigDecimal combinedOdds;

    /** 预计回报 */
    private BigDecimal estimatedReturn;

    /** 实际本金（选填，非金额公式输入） */
    private BigDecimal actualPrincipal;

    /** 实际倍率（选填，非金额公式输入） */
    private BigDecimal actualOdds;

    /** 实际回报（选填，非金额公式输入） */
    private BigDecimal actualReturn;

    /** 与目标金额的偏差 */
    private BigDecimal deviationAmount;

    /** 是否采用 */
    private String adoptedFlag;

    /** 最近审核人 */
    private String reviewBy;

    /** 最近审核时间 */
    private Date reviewTime;

    /** 赛果核验状态（复用 sys_yes_no：Y 已达成，N 未达成，null 未核验） */
    private String verificationStatus;

    /** 最近执行赛果核验的用户名 */
    private String verifyBy;

    /** 最近执行赛果核验的时间 */
    private Date verifyTime;

    /** 组合有效图片集合（非表字段，仅详情返回） */
    private List<Fx67llDortmundReturnImage> images;

    /** 是否已被方案计划引用（非表字段） */
    private Boolean planLinked;

    /** 判断方案占用时排除的当前方案编号（非表字段） */
    private Long excludePlanId;

    /** 组合逐场倍率选择统计（非表字段，由SQL聚合返回） */
    private List<Fx67llDortmundOddsStatistic> oddsStatistics;

    /** 当前有效组合图片数量（非表字段，APP 卡片快速识别用） */
    private Integer imageCount;

    /** 是否存在有效组合图片，Y/N（非表字段，列表筛选与展示用） */
    private String hasUploadedImage;

    /** AI分析业务输出 */
    private String combinationRemark;

    /** 候选完整证据链JSON，仅用于自动AI复核，不参与金额计算 */
    private String evidenceChain;

    /** 候选置信度（0-100），仅用于复核和排序，不参与金额计算 */
    private Integer aiConfidence;

    /** 候选风险说明，仅用于复核 */
    private String riskNotes;

    /** 数据归属用户主键 */
    private Long userId;

    /** 比赛数量 */
    private Integer matchCount;

    /** 组合明细集合 */
    private List<Fx67llDortmundReturnCombinationItem> matches;

    /** 创建开始时间 */
    private String beginCreateTime;

    /** 创建结束时间 */
    private String endCreateTime;

    /** 审核开始时间（非表列，按 review_time 做闭区间筛选） */
    private String beginReviewTime;

    /** 审核结束时间（非表列，按 review_time 做闭区间筛选） */
    private String endReviewTime;

    /** 更新开始时间（非表列，按 update_time 做闭区间筛选） */
    private String beginUpdateTime;

    /** 更新结束时间（非表列，按 update_time 做闭区间筛选） */
    private String endUpdateTime;

    /** 列表排序字段，服务端白名单校验（非表列） */
    private String sortField;

    /** 列表排序方向，asc/desc（非表列） */
    private String sortOrder;

    /** 仅查询未核验组合（非表列；与 adoptedFlag 组合形成工作台默认有效数据口径） */
    private Boolean unverifiedOnly;

    public Long getCombinationId() {
        return combinationId;
    }

    public void setCombinationId(Long combinationId) {
        this.combinationId = combinationId;
    }

    public Long getGenerationId() {
        return generationId;
    }

    public void setGenerationId(Long generationId) {
        this.generationId = generationId;
    }

    public String getGenerationCode() {
        return generationCode;
    }

    public void setGenerationCode(String generationCode) {
        this.generationCode = generationCode;
    }

    public String getGenerationMode() {
        return generationMode;
    }

    public void setGenerationMode(String generationMode) {
        this.generationMode = generationMode;
    }

    public String getGenerationStatus() {
        return generationStatus;
    }

    public void setGenerationStatus(String generationStatus) {
        this.generationStatus = generationStatus;
    }

    public String getResultSource() {
        return resultSource;
    }

    public void setResultSource(String resultSource) {
        this.resultSource = resultSource;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public String getCombinationCode() {
        return combinationCode;
    }

    public void setCombinationCode(String combinationCode) {
        this.combinationCode = combinationCode;
    }

    public String getCombinationTitle() {
        return combinationTitle;
    }

    public void setCombinationTitle(String combinationTitle) {
        this.combinationTitle = combinationTitle;
    }

    public String getCombinationReason() {
        return combinationReason;
    }

    public void setCombinationReason(String combinationReason) {
        this.combinationReason = combinationReason;
    }

    public BigDecimal getCombinedOdds() {
        return combinedOdds;
    }

    public void setCombinedOdds(BigDecimal combinedOdds) {
        this.combinedOdds = combinedOdds;
    }

    public BigDecimal getEstimatedReturn() {
        return estimatedReturn;
    }

    public void setEstimatedReturn(BigDecimal estimatedReturn) {
        this.estimatedReturn = estimatedReturn;
    }

    public BigDecimal getActualPrincipal() {
        return actualPrincipal;
    }

    public void setActualPrincipal(BigDecimal actualPrincipal) {
        this.actualPrincipal = actualPrincipal;
    }

    public BigDecimal getActualOdds() {
        return actualOdds;
    }

    public void setActualOdds(BigDecimal actualOdds) {
        this.actualOdds = actualOdds;
    }

    public BigDecimal getActualReturn() {
        return actualReturn;
    }

    public void setActualReturn(BigDecimal actualReturn) {
        this.actualReturn = actualReturn;
    }

    public BigDecimal getDeviationAmount() {
        return deviationAmount;
    }

    public void setDeviationAmount(BigDecimal deviationAmount) {
        this.deviationAmount = deviationAmount;
    }

    public String getAdoptedFlag() {
        return adoptedFlag;
    }

    public void setAdoptedFlag(String adoptedFlag) {
        this.adoptedFlag = adoptedFlag;
    }

    public String getReviewBy() {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy) {
        this.reviewBy = reviewBy;
    }

    public Date getReviewTime() {
        return reviewTime;
    }

    public void setReviewTime(Date reviewTime) {
        this.reviewTime = reviewTime;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getVerifyBy() {
        return verifyBy;
    }

    public void setVerifyBy(String verifyBy) {
        this.verifyBy = verifyBy;
    }

    public Date getVerifyTime() {
        return verifyTime;
    }

    public void setVerifyTime(Date verifyTime) {
        this.verifyTime = verifyTime;
    }

    public List<Fx67llDortmundReturnImage> getImages() {
        return images;
    }

    public void setImages(List<Fx67llDortmundReturnImage> images) {
        this.images = images;
    }

    public Boolean getPlanLinked() {
        return planLinked;
    }

    public void setPlanLinked(Boolean planLinked) {
        this.planLinked = planLinked;
    }

    public Long getExcludePlanId() {
        return excludePlanId;
    }

    public void setExcludePlanId(Long excludePlanId) {
        this.excludePlanId = excludePlanId;
    }

    public List<Fx67llDortmundOddsStatistic> getOddsStatistics() {
        return oddsStatistics;
    }

    public void setOddsStatistics(List<Fx67llDortmundOddsStatistic> oddsStatistics) {
        this.oddsStatistics = oddsStatistics;
    }

    public Integer getImageCount() {
        return imageCount;
    }

    public void setImageCount(Integer imageCount) {
        this.imageCount = imageCount;
    }

    public String getHasUploadedImage() {
        return hasUploadedImage;
    }

    public void setHasUploadedImage(String hasUploadedImage) {
        this.hasUploadedImage = hasUploadedImage;
    }

    public String getCombinationRemark() {
        return combinationRemark;
    }

    public void setCombinationRemark(String combinationRemark) {
        this.combinationRemark = combinationRemark;
    }

    public String getEvidenceChain() {
        return evidenceChain;
    }

    public void setEvidenceChain(String evidenceChain) {
        this.evidenceChain = evidenceChain;
    }

    public Integer getAiConfidence() {
        return aiConfidence;
    }

    public void setAiConfidence(Integer aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public String getRiskNotes() {
        return riskNotes;
    }

    public void setRiskNotes(String riskNotes) {
        this.riskNotes = riskNotes;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getMatchCount() {
        return matchCount;
    }

    public void setMatchCount(Integer matchCount) {
        this.matchCount = matchCount;
    }

    public List<Fx67llDortmundReturnCombinationItem> getMatches() {
        return matches;
    }

    public void setMatches(List<Fx67llDortmundReturnCombinationItem> matches) {
        this.matches = matches;
    }

    public String getBeginCreateTime() {
        return beginCreateTime;
    }

    public void setBeginCreateTime(String beginCreateTime) {
        this.beginCreateTime = beginCreateTime;
    }

    public String getEndCreateTime() {
        return endCreateTime;
    }

    public void setEndCreateTime(String endCreateTime) {
        this.endCreateTime = endCreateTime;
    }

    public String getBeginReviewTime() {
        return beginReviewTime;
    }

    public void setBeginReviewTime(String beginReviewTime) {
        this.beginReviewTime = beginReviewTime;
    }

    public String getEndReviewTime() {
        return endReviewTime;
    }

    public void setEndReviewTime(String endReviewTime) {
        this.endReviewTime = endReviewTime;
    }

    public String getBeginUpdateTime() {
        return beginUpdateTime;
    }

    public void setBeginUpdateTime(String beginUpdateTime) {
        this.beginUpdateTime = beginUpdateTime;
    }

    public String getEndUpdateTime() {
        return endUpdateTime;
    }

    public void setEndUpdateTime(String endUpdateTime) {
        this.endUpdateTime = endUpdateTime;
    }

    public String getSortField() {
        return sortField;
    }

    public void setSortField(String sortField) {
        this.sortField = sortField;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Boolean getUnverifiedOnly() {
        return unverifiedOnly;
    }

    public void setUnverifiedOnly(Boolean unverifiedOnly) {
        this.unverifiedOnly = unverifiedOnly;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("combinationId", getCombinationId())
                .append("generationId", getGenerationId())
                .append("generationCode", getGenerationCode())
                .append("generationMode", getGenerationMode())
                .append("generationStatus", getGenerationStatus())
                .append("resultSource", getResultSource())
                .append("keyword", getKeyword())
                .append("matchId", getMatchId())
                .append("combinationCode", getCombinationCode())
                .append("combinationTitle", getCombinationTitle())
                .append("combinationReason", getCombinationReason())
                .append("combinedOdds", getCombinedOdds())
                .append("estimatedReturn", getEstimatedReturn())
                .append("actualPrincipal", getActualPrincipal())
                .append("actualOdds", getActualOdds())
                .append("actualReturn", getActualReturn())
                .append("deviationAmount", getDeviationAmount())
                .append("adoptedFlag", getAdoptedFlag())
                .append("reviewBy", getReviewBy())
                .append("reviewTime", getReviewTime())
                .append("verificationStatus", getVerificationStatus())
                .append("verifyBy", getVerifyBy())
                .append("verifyTime", getVerifyTime())
                .append("beginReviewTime", getBeginReviewTime())
                .append("endReviewTime", getEndReviewTime())
                .append("beginUpdateTime", getBeginUpdateTime())
                .append("endUpdateTime", getEndUpdateTime())
                .append("unverifiedOnly", getUnverifiedOnly())
                .append("images", getImages())
                .append("planLinked", getPlanLinked())
                .append("oddsStatistics", getOddsStatistics())
                .append("imageCount", getImageCount())
                .append("hasUploadedImage", getHasUploadedImage())
                .append("evidenceChain", getEvidenceChain())
                .append("aiConfidence", getAiConfidence())
                .append("riskNotes", getRiskNotes())
                .append("userId", getUserId())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .toString();
    }
}
