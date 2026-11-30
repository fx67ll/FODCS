package com.ruoyi.fx67ll.dortmund.service;

import java.util.List;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicMatch;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOdds;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicMatchExcel;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundMatchImportValidationResult;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundExtra;

/**
 * 比赛记录Service接口
 * 
 * @author ruoyi
 * @date 2026-03-03
 */
public interface IFx67llDortmundBasicMatchService 
{
    /**
     * 查询比赛记录
     * 
     * @param matchId 比赛记录主键
     * @return 比赛记录
     */
    public Fx67llDortmundBasicMatch selectFx67llDortmundBasicMatchByMatchId(Long matchId);

    /**
     * 按当前用户数据范围查询比赛详情。
     * <p>普通用户仅能读取本人比赛；全部数据权限角色可读取全量比赛。</p>
     *
     * @param matchId 比赛记录主键
     * @return 当前用户可访问的比赛详情
     */
    public Fx67llDortmundBasicMatch selectFx67llDortmundBasicMatchDetailForCurrentUser(Long matchId);

    /**
     * 按当前用户数据范围查询比赛当前有效倍率版本。
     * <p>移动端赛果录入只读展示让分值；无有效版本时返回 null，由界面展示空状态，
     * 不能把“尚未维护倍率”当作接口异常。</p>
     *
     * @param matchId 比赛记录主键
     * @return 当前有效倍率记录；未维护时返回 null
     */
    public Fx67llDortmundOdds selectActiveOddsForCurrentUser(Long matchId);

    /**
     * 查询比赛记录列表
     * 
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 比赛记录集合
     */
    public List<Fx67llDortmundBasicMatch> selectFx67llDortmundBasicMatchList(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch);

    /**
     * 按当前用户数据范围查询比赛记录列表。
     * <p>普通用户强制按本人 user_id 过滤；全部数据权限角色不强行收窄归属范围。</p>
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 当前用户可访问的比赛记录集合
     */
    public List<Fx67llDortmundBasicMatch> selectFx67llDortmundBasicMatchListForCurrentUser(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch);

    /**
     * 新增比赛记录
     * 
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 结果
     */
    public int insertFx67llDortmundBasicMatch(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch);

    /**
     * 修改比赛记录
     * 
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 结果
     */
    public int updateFx67llDortmundBasicMatch(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch);

    /**
     * APP 端只更新比赛赛果与倍率赛果。
     * <p>
     * 移动端详情只允许补录或修正赛果，不允许改变赛季、主客队、开赛时间等编排字段；
     * 赛果变化时沿用 Web 端规则失效方案摘要和回报组合核验结论。
     * </p>
     *
     * @param matchId     比赛记录主键
     * @param matchResult 常规赛果，可为空表示清除
     * @param oddsResult  倍率赛果，可为空表示清除
     * @return 结果
     */
    public int updateMatchResultsForApp(Long matchId, String matchResult, String oddsResult);

    /**
     * 批量删除比赛记录
     * 
     * @param matchIds 需要删除的比赛记录主键集合
     * @return 结果
     */
    public int deleteFx67llDortmundBasicMatchByMatchIds(Long[] matchIds);

    /**
     * 删除比赛记录信息
     * 
     * @param matchId 比赛记录主键
     * @return 结果
     */
    public int deleteFx67llDortmundBasicMatchByMatchId(Long matchId);

    /**
     * 批量导入第三方AI或用户粘贴的标准化比赛 JSON。
     * <p>赛季和球队按业务名称/编码解析为当前用户可访问的主键；所有条目先完成校验再统一写入，
     * 任一条错误都会给出带条目序号的原因并回滚整批，保证页面预览序号与后端提示一致。</p>
     *
     * @param rows 用户确认插入的标准化比赛条目
     * @return 导入成功条数
     */
    public int importFx67llDortmundBasicMatchJson(List<Fx67llDortmundBasicMatchExcel> rows);

    /**
     * 只读校验比赛记录 JSON，不写入任何数据。
     * <p>
     * 与正式导入共用赛季自动取值、球队引用、比赛唯一性和倍率字段规则，
     * 返回逐行结果供前端定位无效条目；真正写入前仍会再次执行同一套校验。</p>
     *
     * @param rows 待校验的标准化比赛条目
     * @return 整批采用赛季与逐行校验结果
     */
    public Fx67llDortmundMatchImportValidationResult validateFx67llDortmundBasicMatchJson(
            List<Fx67llDortmundBasicMatchExcel> rows);

    /**
     * 批量导入既有比赛的赛果与倍率记录。
     * <p>仅按 matchCode 定位当前用户可维护的比赛，不创建或改动比赛编排字段；
     * 赛果变化沿用统一失效规则，倍率记录在同一事务内写入。</p>
     *
     * @param rows 用户确认写入的比赛结果条目
     * @return 导入成功条数
     */
    public int importFx67llDortmundBasicMatchResultJson(List<Fx67llDortmundBasicMatchExcel> rows);

    /**
     * 只读校验既有比赛的赛果与倍率记录 JSON，不更新任何数据。
     *
     * @param rows 待校验的比赛结果条目
     * @return 逐行校验结果
     */
    public Fx67llDortmundMatchImportValidationResult validateFx67llDortmundBasicMatchResultJson(
            List<Fx67llDortmundBasicMatchExcel> rows);
}
