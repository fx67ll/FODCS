package com.ruoyi.fx67ll.dortmund.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 比赛 JSON 导入的后端只读校验结果。
 * <p>
 * 校验与真正写入复用同一套引用解析、唯一性和倍率字段规则，但不会创建任何业务数据。
 * 前端按 sequence 将行结果合并回预览，并仅允许勾选 valid=true 的条目进入确认写入步骤。</p>
 *
 * @author fx67ll
 * @date 2026-11-28
 */
public class Fx67llDortmundMatchImportValidationResult {
    /** 本次请求识别的总行数。 */
    private int totalCount;

    /** 服务端确认可写入的行数。 */
    private int validCount;

    /** 服务端确认需要修正的行数。 */
    private int invalidCount;

    /** 本次导入统一采用的赛季主键；没有可用赛季时为空。 */
    private Long seasonId;

    /** 本次导入统一采用的赛季名称，用于前端明确展示自动取值结果。 */
    private String seasonName;

    /** 整批级错误，例如当前账号没有任何可用赛季。 */
    private String globalError;

    /** 按原始请求顺序返回的逐行校验结果。 */
    private List<Row> rows = new ArrayList<>();

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getValidCount() {
        return validCount;
    }

    public void setValidCount(int validCount) {
        this.validCount = validCount;
    }

    public int getInvalidCount() {
        return invalidCount;
    }

    public void setInvalidCount(int invalidCount) {
        this.invalidCount = invalidCount;
    }

    public Long getSeasonId() {
        return seasonId;
    }

    public void setSeasonId(Long seasonId) {
        this.seasonId = seasonId;
    }

    public String getSeasonName() {
        return seasonName;
    }

    public void setSeasonName(String seasonName) {
        this.seasonName = seasonName;
    }

    public String getGlobalError() {
        return globalError;
    }

    public void setGlobalError(String globalError) {
        this.globalError = globalError;
    }

    public List<Row> getRows() {
        return rows;
    }

    public void setRows(List<Row> rows) {
        this.rows = rows;
    }

    /**
     * 单行校验结果。
     */
    public static class Row {
        /** 与导入预览一致的 1 基序号。 */
        private int sequence;

        /** 该行是否已通过服务端全部只读校验。 */
        private boolean valid;

        /** 该行需要修正的原因；通过时为空数组。 */
        private List<String> errors = new ArrayList<>();

        /** 主队是否已在当前账号可见球队中精确命中。 */
        private boolean homeTeamMatched;

        /** 客队是否已在当前账号可见球队中精确命中。 */
        private boolean awayTeamMatched;

        /** 主队未精确命中时，服务端返回的唯一最高相似度候选；仅用于人工确认。 */
        private TeamMatch homeTeamMatch;

        /** 客队未精确命中时，服务端返回的唯一最高相似度候选；仅用于人工确认。 */
        private TeamMatch awayTeamMatch;

        public Row() {
        }

        public Row(int sequence, boolean valid, List<String> errors) {
            this.sequence = sequence;
            this.valid = valid;
            this.errors = errors == null ? new ArrayList<String>() : errors;
        }

        public int getSequence() {
            return sequence;
        }

        public void setSequence(int sequence) {
            this.sequence = sequence;
        }

        public boolean isValid() {
            return valid;
        }

        public void setValid(boolean valid) {
            this.valid = valid;
        }

        public List<String> getErrors() {
            return errors;
        }

        public void setErrors(List<String> errors) {
            this.errors = errors;
        }

        public boolean isHomeTeamMatched() {
            return homeTeamMatched;
        }

        public void setHomeTeamMatched(boolean homeTeamMatched) {
            this.homeTeamMatched = homeTeamMatched;
        }

        public boolean isAwayTeamMatched() {
            return awayTeamMatched;
        }

        public void setAwayTeamMatched(boolean awayTeamMatched) {
            this.awayTeamMatched = awayTeamMatched;
        }

        public TeamMatch getHomeTeamMatch() {
            return homeTeamMatch;
        }

        public void setHomeTeamMatch(TeamMatch homeTeamMatch) {
            this.homeTeamMatch = homeTeamMatch;
        }

        public TeamMatch getAwayTeamMatch() {
            return awayTeamMatch;
        }

        public void setAwayTeamMatch(TeamMatch awayTeamMatch) {
            this.awayTeamMatch = awayTeamMatch;
        }
    }

    /**
     * 未精确命中球队时返回的唯一相似候选。
     * <p>候选不会自动写入，前端必须展示原名称、相似度和球队信息，并由用户二次确认或改用球队选择器。</p>
     */
    public static class TeamMatch {
        /** 候选球队主键。 */
        private Long teamId;

        /** 候选球队编码，确认采用后作为正式导入的精确引用。 */
        private String teamCode;

        /** 候选球队全称。 */
        private String teamName;

        /** 候选球队昵称，便于用户核对常见叫法。 */
        private String teamNameShort;

        /** 候选球队英文名。 */
        private String teamNameEn;

        /** 候选球队主场。 */
        private String teamVenue;

        /** 候选球队地区/联赛。 */
        private String teamCountry;

        /** 导入 JSON 中用户填写的原始球队名称。 */
        private String inputName;

        /** 名称归一化后的最高相似度，范围 0-1，保留四位小数。 */
        private double similarity;

        /** 面向用户展示的置信提示：高度相似、可能相似。 */
        private String confidence;

        public Long getTeamId() {
            return teamId;
        }

        public void setTeamId(Long teamId) {
            this.teamId = teamId;
        }

        public String getTeamCode() {
            return teamCode;
        }

        public void setTeamCode(String teamCode) {
            this.teamCode = teamCode;
        }

        public String getTeamName() {
            return teamName;
        }

        public void setTeamName(String teamName) {
            this.teamName = teamName;
        }

        public String getTeamNameShort() {
            return teamNameShort;
        }

        public void setTeamNameShort(String teamNameShort) {
            this.teamNameShort = teamNameShort;
        }

        public String getTeamNameEn() {
            return teamNameEn;
        }

        public void setTeamNameEn(String teamNameEn) {
            this.teamNameEn = teamNameEn;
        }

        public String getTeamVenue() {
            return teamVenue;
        }

        public void setTeamVenue(String teamVenue) {
            this.teamVenue = teamVenue;
        }

        public String getTeamCountry() {
            return teamCountry;
        }

        public void setTeamCountry(String teamCountry) {
            this.teamCountry = teamCountry;
        }

        public String getInputName() {
            return inputName;
        }

        public void setInputName(String inputName) {
            this.inputName = inputName;
        }

        public double getSimilarity() {
            return similarity;
        }

        public void setSimilarity(double similarity) {
            this.similarity = similarity;
        }

        public String getConfidence() {
            return confidence;
        }

        public void setConfidence(String confidence) {
            this.confidence = confidence;
        }
    }
}
