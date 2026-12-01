package com.ruoyi.fx67ll.dortmund.domain;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 回报组合逐场倍率选择统计对象。
 * <p>由组合、明细、比赛与球队联表聚合生成，不新增统计表或统计字段。</p>
 *
 * @author fx67ll
 * @date 2026-12-01
 */
public class Fx67llDortmundOddsStatistic {
    /** 回报组合主键 */
    private Long combinationId;

    /** 回报组合编码 */
    private String combinationCode;

    /** 回报组合标题 */
    private String combinationTitle;

    /** 比赛主键 */
    private Long matchId;

    /** 比赛编码 */
    private String matchCode;

    /** 主队名称 */
    private String homeTeamName;

    /** 客队名称 */
    private String awayTeamName;

    /** 比赛开球时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date matchTime;

    /** 组合选择的倍率类型 */
    private String selectionType;

    /** 生成时冻结的倍率值 */
    private BigDecimal oddsValueSnapshot;

    /** 比赛常规赛果 */
    private String matchResult;

    /** 比赛倍率赛果，逗号分隔 */
    private String oddsResult;

    public Long getCombinationId() {
        return combinationId;
    }

    public void setCombinationId(Long combinationId) {
        this.combinationId = combinationId;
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

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public String getMatchCode() {
        return matchCode;
    }

    public void setMatchCode(String matchCode) {
        this.matchCode = matchCode;
    }

    public String getHomeTeamName() {
        return homeTeamName;
    }

    public void setHomeTeamName(String homeTeamName) {
        this.homeTeamName = homeTeamName;
    }

    public String getAwayTeamName() {
        return awayTeamName;
    }

    public void setAwayTeamName(String awayTeamName) {
        this.awayTeamName = awayTeamName;
    }

    public Date getMatchTime() {
        return matchTime;
    }

    public void setMatchTime(Date matchTime) {
        this.matchTime = matchTime;
    }

    public String getSelectionType() {
        return selectionType;
    }

    public void setSelectionType(String selectionType) {
        this.selectionType = selectionType;
    }

    public BigDecimal getOddsValueSnapshot() {
        return oddsValueSnapshot;
    }

    public void setOddsValueSnapshot(BigDecimal oddsValueSnapshot) {
        this.oddsValueSnapshot = oddsValueSnapshot;
    }

    public String getMatchResult() {
        return matchResult;
    }

    public void setMatchResult(String matchResult) {
        this.matchResult = matchResult;
    }

    public String getOddsResult() {
        return oddsResult;
    }

    public void setOddsResult(String oddsResult) {
        this.oddsResult = oddsResult;
    }
}
