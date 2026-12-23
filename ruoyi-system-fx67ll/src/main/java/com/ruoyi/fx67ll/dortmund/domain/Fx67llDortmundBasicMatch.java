package com.ruoyi.fx67ll.dortmund.domain;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.List;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundInfoPoint;

/**
 * 比赛记录对象 fx67ll_dortmund_match
 *
 * @author ruoyi
 * @date 2026-03-03
 */
public class Fx67llDortmundBasicMatch extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * 比赛唯一标识（主键）
     */
    private Long matchId;

    /**
     * 官方比赛标识（创建后不可修改）
     */
    @Excel(name = "比赛编码")
    private String matchCode;

    /**
     * 同步新增的首条倍率记录（非表字段）
     */
    private Fx67llDortmundOdds newOdds;

    /**
     * 所属赛季ID（外键，关联fx67ll_dortmund_season.season_id）
     */
    @Excel(name = "所属赛季ID", readConverterExp = "外=键，关联fx67ll_dortmund_season.season_id")
    private Long seasonId;

    /**
     * 赛季名称（关联查询）
     */
    @Excel(name = "赛季名称")
    private String seasonName;

    /**
     * 主队球队ID（外键，关联fx67ll_dortmund_team.team_id）
     */
    @Excel(name = "主队球队ID", readConverterExp = "外=键，关联fx67ll_dortmund_team.team_id")
    private Long homeTeamId;

    /**
     * 主队名称（关联查询）
     */
    @Excel(name = "主队名称")
    private String homeTeamName;

    /** 主队所属地区/联赛（关联球队表查询，用于前端联赛主题，不落比赛表）。 */
    private String homeTeamCountry;

    /** 主队编码（关联球队表查询，仅用于身份识别与导出，不参与联赛主题推断）。 */
    private String homeTeamCode;

    /**
     * 客队球队ID（外键，关联fx67ll_dortmund_team.team_id）
     */
    @Excel(name = "客队球队ID", readConverterExp = "外=键，关联fx67ll_dortmund_team.team_id")
    private Long awayTeamId;

    /**
     * 客队名称（关联查询）
     */
    @Excel(name = "客队名称")
    private String awayTeamName;

    /** 客队所属地区/联赛（关联球队表查询，用于前端联赛主题，不落比赛表）。 */
    private String awayTeamCountry;

    /** 客队编码（关联球队表查询，仅用于身份识别与导出，不参与联赛主题推断）。 */
    private String awayTeamCode;

    /**
     * 对阵球队名称（查询字段，主客队任一匹配）
     */
    private String teamName;

    /**
     * 比赛模糊关键字（非表列，匹配比赛编码或主客队名称）
     */
    private String keyword;

    /**
     * 比赛开球时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "比赛开球时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date matchTime;

    /**
     * 比赛举办场地名称
     */
    @Excel(name = "比赛举办场地名称")
    private String matchVenue;

    /**
     * 比赛状态（字典码：0-正常，1-关闭）
     */
    @Excel(name = "比赛状态", readConverterExp = "字=典码：0-正常，1-关闭")
    private String matchStatus;

    /**
     * AI分析次数（统计该比赛已生成的分析报告数量）
     */
    @Excel(name = "AI分析次数", readConverterExp = "统=计该比赛已生成的分析报告数量")
    private Integer analysisCount;

    /** 当前有效odds筛选标记（Y/N，非表列） */
    private String hasActiveOdds;

    /** 引用该比赛的已采用回报组合数（展示字段，非表列） */
    private Integer adoptedCombinationCount;

    /** 比赛结果（字典码：0-主队胜，1-平局，2-客队胜） */
    @Excel(name = "比赛结果", readConverterExp = "字=典码：0-主队胜，1-平局，2-客队胜")
    private String matchResult;

    /** 倍率赛果（逗号分隔的倍率类型编码：HW/DR/AW/HH/HD/HA，可多选） */
    @Excel(name = "倍率赛果")
    private String oddsResult;

    /**
     * 倍率赛果筛选令牌（非表列）。
     * 每个元素匹配以逗号分隔的 odds_result 中的单个标准值；U 为“未登记”查询哨兵。
     */
    private List<String> oddsResultFilters;

    /**
     * 仅查询待补录记录（非表列）：常规赛果或倍率赛果至少一项未登记。
     * 比赛记录列表默认使用该口径，未传此参数时保持原有筛选语义。
     */
    private Boolean pendingRegistration;

    /**
     * 仅查询已登记记录（非表列）：常规赛果或倍率赛果至少一项已登记。
     */
    private Boolean registeredOnly;

    /**
     * 比赛时间排序方向（非表列：asc-最早优先，其他或空-最新优先）
     */
    private String matchTimeSort;

    /**
     * 比赛业务备注（如轮次、特殊说明）
     */
    @Excel(name = "比赛业务备注", readConverterExp = "如=轮次、特殊说明")
    private String matchRemark;

    /**
     * 新增赛季对象（新增比赛时同时创建赛季，仅比赛接口支持该嵌套新增）
     */
    private Fx67llDortmundBasicSeason newSeason;

    /**
     * 新增主队对象（新增比赛时同时创建主队，仅比赛接口支持该嵌套新增）
     */
    private Fx67llDortmundBasicTeam newHomeTeam;

    /**
     * 新增客队对象（新增比赛时同时创建客队，仅比赛接口支持该嵌套新增）
     */
    private Fx67llDortmundBasicTeam newAwayTeam;

    /**
     * 创建比赛时同步创建的关联信息点
     */
    private List<Fx67llDortmundInfoPoint> newInfoPoints;


    /**
     * 逻辑删除标志（字典码：0-存在，2-已删除）
     */
    private String delFlag;

    /**
     * 用户ID
     */
    @Excel(name = "用户ID")
    private Long userId;

    /**
     * 创建开始时间
     */
    private String beginCreateTime;

    /**
     * 创建结束时间
     */
    private String endCreateTime;

    /**
     * 更新开始时间
     */
    private String beginUpdateTime;

    /**
     * 更新结束时间
     */
    private String endUpdateTime;

    /**
     * 比赛开始时间查询参数
     */
    private String beginMatchTime;

    /**
     * 比赛结束时间查询参数
     */
    private String endMatchTime;


    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getMatchId() {
        return matchId;
    }

    public String getMatchCode() {
        return matchCode;
    }

    public void setMatchCode(String matchCode) {
        this.matchCode = matchCode;
    }

    public Fx67llDortmundOdds getNewOdds() {
        return newOdds;
    }

    public void setNewOdds(Fx67llDortmundOdds newOdds) {
        this.newOdds = newOdds;
    }

    public void setSeasonId(Long seasonId) {
        this.seasonId = seasonId;
    }

    public Long getSeasonId() {
        return seasonId;
    }

    public String getSeasonName() {
        return seasonName;
    }

    public void setSeasonName(String seasonName) {
        this.seasonName = seasonName;
    }

    public void setHomeTeamId(Long homeTeamId) {
        this.homeTeamId = homeTeamId;
    }

    public Long getHomeTeamId() {
        return homeTeamId;
    }

    public String getHomeTeamName() {
        return homeTeamName;
    }

    public void setHomeTeamName(String homeTeamName) {
        this.homeTeamName = homeTeamName;
    }

    public String getHomeTeamCountry() {
        return homeTeamCountry;
    }

    public void setHomeTeamCountry(String homeTeamCountry) {
        this.homeTeamCountry = homeTeamCountry;
    }

    public String getHomeTeamCode() {
        return homeTeamCode;
    }

    public void setHomeTeamCode(String homeTeamCode) {
        this.homeTeamCode = homeTeamCode;
    }

    public void setAwayTeamId(Long awayTeamId) {
        this.awayTeamId = awayTeamId;
    }

    public Long getAwayTeamId() {
        return awayTeamId;
    }

    public String getAwayTeamName() {
        return awayTeamName;
    }

    public void setAwayTeamName(String awayTeamName) {
        this.awayTeamName = awayTeamName;
    }

    public String getAwayTeamCountry() {
        return awayTeamCountry;
    }

    public void setAwayTeamCountry(String awayTeamCountry) {
        this.awayTeamCountry = awayTeamCountry;
    }

    public String getAwayTeamCode() {
        return awayTeamCode;
    }

    public void setAwayTeamCode(String awayTeamCode) {
        this.awayTeamCode = awayTeamCode;
    }

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public void setMatchTime(Date matchTime) {
        this.matchTime = matchTime;
    }

    public Date getMatchTime() {
        return matchTime;
    }

    public void setMatchVenue(String matchVenue) {
        this.matchVenue = matchVenue;
    }

    public String getMatchVenue() {
        return matchVenue;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setAnalysisCount(Integer analysisCount) {
        this.analysisCount = analysisCount;
    }

    public Integer getAnalysisCount() {
        return analysisCount;
    }

    public String getHasActiveOdds() {
        return hasActiveOdds;
    }

    public void setHasActiveOdds(String hasActiveOdds) {
        this.hasActiveOdds = hasActiveOdds;
    }

    public Integer getAdoptedCombinationCount() {
        return adoptedCombinationCount;
    }

    public void setAdoptedCombinationCount(Integer adoptedCombinationCount) {
        this.adoptedCombinationCount = adoptedCombinationCount;
    }

    public void setMatchResult(String matchResult)
    {
        this.matchResult = matchResult;
    }

    public String getMatchResult()
    {
        return matchResult;
    }

    public void setOddsResult(String oddsResult) {
        this.oddsResult = oddsResult;
    }

    public String getOddsResult() {
        return oddsResult;
    }

    public List<String> getOddsResultFilters() {
        return oddsResultFilters;
    }

    public void setOddsResultFilters(List<String> oddsResultFilters) {
        this.oddsResultFilters = oddsResultFilters;
    }

    public Boolean getPendingRegistration() {
        return pendingRegistration;
    }

    public void setPendingRegistration(Boolean pendingRegistration) {
        this.pendingRegistration = pendingRegistration;
    }

    public Boolean getRegisteredOnly() {
        return registeredOnly;
    }

    public void setRegisteredOnly(Boolean registeredOnly) {
        this.registeredOnly = registeredOnly;
    }

    public String getMatchTimeSort() {
        return matchTimeSort;
    }

    public void setMatchTimeSort(String matchTimeSort) {
        this.matchTimeSort = matchTimeSort;
    }

    public void setMatchRemark(String matchRemark) {
        this.matchRemark = matchRemark;
    }

    public String getMatchRemark() {
        return matchRemark;
    }

    public Fx67llDortmundBasicSeason getNewSeason() {
        return newSeason;
    }

    public void setNewSeason(Fx67llDortmundBasicSeason newSeason) {
        this.newSeason = newSeason;
    }

    public Fx67llDortmundBasicTeam getNewHomeTeam() {
        return newHomeTeam;
    }

    public void setNewHomeTeam(Fx67llDortmundBasicTeam newHomeTeam) {
        this.newHomeTeam = newHomeTeam;
    }

    public Fx67llDortmundBasicTeam getNewAwayTeam() {
        return newAwayTeam;
    }

    public void setNewAwayTeam(Fx67llDortmundBasicTeam newAwayTeam) {
        this.newAwayTeam = newAwayTeam;
    }

    public List<Fx67llDortmundInfoPoint> getNewInfoPoints() {
        return newInfoPoints;
    }

    public void setNewInfoPoints(List<Fx67llDortmundInfoPoint> newInfoPoints) {
        this.newInfoPoints = newInfoPoints;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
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

    public String getBeginMatchTime() {
        return beginMatchTime;
    }

    public void setBeginMatchTime(String beginMatchTime) {
        this.beginMatchTime = beginMatchTime;
    }

    public String getEndMatchTime() {
        return endMatchTime;
    }

    public void setEndMatchTime(String endMatchTime) {
        this.endMatchTime = endMatchTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("matchId", getMatchId())
                .append("matchCode", getMatchCode())
                .append("newOdds", getNewOdds())
                .append("seasonId", getSeasonId())
                .append("seasonName", getSeasonName())
                .append("homeTeamId", getHomeTeamId())
                .append("homeTeamName", getHomeTeamName())
                .append("homeTeamCountry", getHomeTeamCountry())
                .append("homeTeamCode", getHomeTeamCode())
                .append("awayTeamId", getAwayTeamId())
                .append("awayTeamName", getAwayTeamName())
                .append("awayTeamCountry", getAwayTeamCountry())
                .append("awayTeamCode", getAwayTeamCode())
                .append("teamName", getTeamName())
                .append("keyword", getKeyword())
                .append("matchTime", getMatchTime())
                .append("matchVenue", getMatchVenue())
                .append("matchStatus", getMatchStatus())
                .append("analysisCount", getAnalysisCount())
                .append("hasActiveOdds", getHasActiveOdds())
                .append("adoptedCombinationCount", getAdoptedCombinationCount())
                .append("matchResult", getMatchResult())
                .append("oddsResult", getOddsResult())
                .append("oddsResultFilters", getOddsResultFilters())
                .append("pendingRegistration", getPendingRegistration())
                .append("registeredOnly", getRegisteredOnly())
                .append("matchRemark", getMatchRemark())
                .append("newSeason", getNewSeason())
                .append("newHomeTeam", getNewHomeTeam())
                .append("newAwayTeam", getNewAwayTeam())
                .append("newInfoPoints", getNewInfoPoints())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("delFlag", getDelFlag())
                .append("userId", getUserId())
                .append("beginCreateTime", getBeginCreateTime())
                .append("endCreateTime", getEndCreateTime())
                .append("beginUpdateTime", getBeginUpdateTime())
                .append("endUpdateTime", getEndUpdateTime())
                .append("beginMatchTime", getBeginMatchTime())
                .append("endMatchTime", getEndMatchTime())
                .append("matchTimeSort", getMatchTimeSort())
                .toString();
    }
}
