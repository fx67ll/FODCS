package com.ruoyi.fx67ll.dortmund.domain;

import java.math.BigDecimal;
import java.util.Date;

import com.ruoyi.common.annotation.Excel;

/**
 * Dortmund回报组合导出响应对象
 *
 * @author fx67ll
 * @date 2026-11-09
 */
public class Fx67llDortmundReturnCombinationExportResponse {
    @Excel(name = "回报组合编码")
    private String combinationCode;

    @Excel(name = "生成批次编码")
    private String generationCode;

    @Excel(name = "生成模式")
    private String generationMode;

    @Excel(name = "组合标题")
    private String combinationTitle;

    @Excel(name = "组合倍率")
    private BigDecimal combinedOdds;

    @Excel(name = "预计回报")
    private BigDecimal estimatedReturn;

    @Excel(name = "目标偏差")
    private BigDecimal deviationAmount;

    @Excel(name = "实际本金")
    private BigDecimal actualPrincipal;

    @Excel(name = "实际倍率")
    private BigDecimal actualOdds;

    @Excel(name = "实际回报")
    private BigDecimal actualReturn;

    @Excel(name = "是否采用")
    private String adoptedFlag;

    @Excel(name = "比赛数量")
    private Integer matchCount;

    @Excel(name = "审核人")
    private String reviewBy;

    @Excel(name = "审核时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;

    @Excel(name = "核验状态")
    private String verificationStatus;

    @Excel(name = "创建时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    public Fx67llDortmundReturnCombinationExportResponse(Fx67llDortmundReturnCombination source) {
        this.combinationCode = source.getCombinationCode();
        this.generationCode = source.getGenerationCode();
        this.generationMode = source.getGenerationMode();
        this.combinationTitle = source.getCombinationTitle();
        this.combinedOdds = source.getCombinedOdds();
        this.estimatedReturn = source.getEstimatedReturn();
        this.deviationAmount = source.getDeviationAmount();
        this.actualPrincipal = source.getActualPrincipal();
        this.actualOdds = source.getActualOdds();
        this.actualReturn = source.getActualReturn();
        this.adoptedFlag = source.getAdoptedFlag();
        this.matchCount = source.getMatchCount();
        this.reviewBy = source.getReviewBy();
        this.reviewTime = source.getReviewTime();
        this.verificationStatus = toVerificationStatusLabel(source.getVerificationStatus());
        this.createTime = source.getCreateTime();
    }

    private String toVerificationStatusLabel(String status) {
        if ("Y".equals(status)) {
            return "已达成";
        }
        if ("N".equals(status)) {
            return "未达成";
        }
        return "未核验";
    }

    public BigDecimal getActualPrincipal() {
        return actualPrincipal;
    }

    public BigDecimal getActualOdds() {
        return actualOdds;
    }

    public BigDecimal getActualReturn() {
        return actualReturn;
    }
}
