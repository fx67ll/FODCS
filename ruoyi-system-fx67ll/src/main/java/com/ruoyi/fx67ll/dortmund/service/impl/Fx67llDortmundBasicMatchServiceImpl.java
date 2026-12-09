package com.ruoyi.fx67ll.dortmund.service.impl;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.fx67ll.dortmund.config.DortmundModuleConfig;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicMatch;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicMatchExcel;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicSeason;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicTeam;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundInfoPoint;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundMatchImportValidationResult;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundMatchMultiplierImport;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOdds;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlanMatchRel;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundBasicMatchMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundInfoPointMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundOddsMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundPlanMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundPlanMatchRelMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnCombinationMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnCombinationItemMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnEvidenceMapper;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundBasicMatchService;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundBasicSeasonService;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundBasicTeamService;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundInfoPointService;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundOddsService;
import com.ruoyi.fx67ll.dortmund.support.DortmundDataScope;
import com.ruoyi.fx67ll.dortmund.support.DortmundFieldValidator;
import com.ruoyi.fx67ll.dortmund.support.DortmundWeightCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 比赛记录Service业务层处理
 * <p>
 * 比赛是赛季、主客队、信息点和倍率的聚合根。新增可在同一事务内创建赛季/球队/首条有效倍率/信息点；
 * 修改禁止改变比赛编码或嵌套新建，赛果变化会使关联方案摘要失效。
 *
 * @author ruoyi
 * @date 2026-03-03
 */
@Service
public class Fx67llDortmundBasicMatchServiceImpl implements IFx67llDortmundBasicMatchService {
    /** 比赛 JSON 单次导入上限，避免超大请求在单事务内长时间占用连接。 */
    private static final int MAX_IMPORT_ROWS = 1000;

    /** 自动生成比赛编码的随机源；仅用于补足日期后的六位随机段。 */
    private static final SecureRandom MATCH_CODE_RANDOM = new SecureRandom();

    /** 单场比赛一次导入的倍率记录上限，避免异常 JSON 放大事务和校验开销。 */
    private static final int MAX_MULTIPLIERS_PER_MATCH = 5;

    /**
     * 比赛导入球队名称的第二轮模糊匹配阈值。
     * <p>首选永远是编码或名称精确匹配；只有只读校验阶段、精确匹配失败时才返回唯一最高候选，
     * 且候选必须经用户二次确认后才能转为正式编码引用。阈值过高会漏掉常见译名，过低会让
     * 不同球队被误推荐，因此保留 0.70 并配合中文/英文通用后缀归一化。</p>
     */
    private static final double IMPORT_TEAM_FUZZY_MIN_SIMILARITY = 0.70D;

    /** 短名称是候选全称的完整子串时的保底相似度，需配合二次确认使用。 */
    private static final double IMPORT_TEAM_FUZZY_CONTAINMENT_SIMILARITY = 0.86D;

    /** 去除球队名称中的空白、标点和分隔符，统一中英文全半角。 */
    private static final Pattern TEAM_NAME_NOISE = Pattern.compile("[\\s\\p{P}\\p{S}]+");

    /** 去除中文球队名称末尾的通用组织词，避免“多特蒙德”和“多特蒙德足球俱乐部”被判为不同球队。 */
    private static final Pattern TEAM_NAME_CN_SUFFIX = Pattern.compile("(足球俱乐部|足球会|俱乐部|足球)$");

    /** 去除英文球队名称末尾的通用俱乐部词，保留具有辨识度的主体名称。 */
    private static final Pattern TEAM_NAME_EN_SUFFIX = Pattern.compile("(footballclub|football|afc|fc|cf|sc|ac|club)$");

    /** 球队备注中的命名补充标签，支持中英文冒号和“命名/名称”两种历史写法。 */
    private static final Pattern TEAM_REMARK_ALIAS_PREFIX =
            Pattern.compile("(?:球队命名补充|球队名称补充)\\s*[：:]\\s*");

    /** 命名补充内的别名分隔符，统一支持中英文逗号、顿号和分号。 */
    private static final Pattern TEAM_REMARK_ALIAS_SEPARATOR = Pattern.compile("[,，、;；]+");

    /** 自动生成倍率编码的随机源；与手工新增保持相同的可读编码结构。 */
    private static final SecureRandom MULTIPLIER_CODE_RANDOM = new SecureRandom();

    /** 自动生成倍率编码的六位后缀字符集，与前端 generateBusinessCode 保持一致。 */
    private static final char[] MULTIPLIER_CODE_ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    @Autowired
    private Fx67llDortmundBasicMatchMapper fx67llDortmundBasicMatchMapper;

    @Autowired
    private IFx67llDortmundBasicSeasonService fx67llDortmundBasicSeasonService;

    @Autowired
    private IFx67llDortmundBasicTeamService fx67llDortmundBasicTeamService;

    @Autowired
    private IFx67llDortmundInfoPointService fx67llDortmundInfoPointService;

    @Autowired
    private Fx67llDortmundInfoPointMapper fx67llDortmundInfoPointMapper;

    @Autowired
    private Fx67llDortmundPlanMatchRelMapper fx67llDortmundPlanMatchRelMapper;

    @Autowired
    private Fx67llDortmundOddsMapper fx67llDortmundOddsMapper;

    @Autowired
    private Fx67llDortmundPlanMapper fx67llDortmundPlanMapper;

    @Autowired
    private Fx67llDortmundReturnCombinationMapper fx67llDortmundReturnCombinationMapper;

    @Autowired
    private Fx67llDortmundReturnCombinationItemMapper fx67llDortmundReturnCombinationItemMapper;

    @Autowired
    private Fx67llDortmundReturnEvidenceMapper fx67llDortmundReturnEvidenceMapper;

    /** 倍率记录通过现有服务完成字段校验、当前版本切换和审计字段填充。 */
    @Autowired
    @Lazy
    private IFx67llDortmundOddsService fx67llDortmundOddsService;

    /**
     * 查询比赛记录
     *
     * @param matchId 比赛记录主键
     * @return 比赛记录
     */
    @Override
    public Fx67llDortmundBasicMatch selectFx67llDortmundBasicMatchByMatchId(Long matchId) {
        return fx67llDortmundBasicMatchMapper.selectFx67llDortmundBasicMatchByMatchId(matchId);
    }

    /**
     * 按当前用户数据范围查询比赛详情。
     * <p>对象不存在和无权访问统一返回受控提示，避免通过详情接口推断其他用户的数据。</p>
     *
     * @param matchId 比赛记录主键
     * @return 当前用户可访问的比赛
     */
    @Override
    public Fx67llDortmundBasicMatch selectFx67llDortmundBasicMatchDetailForCurrentUser(Long matchId) {
        return requireMatchAccessible(matchId);
    }

    /**
     * 按当前用户数据范围查询比赛当前有效倍率版本。
     * <p>先校验比赛归属，再读取唯一有效倍率；没有有效版本时返回 null，
     * 多条有效版本仍视为数据异常并阻断，避免移动端展示不确定的冻结数据。</p>
     *
     * @param matchId 比赛记录主键
     * @return 当前有效倍率记录；未维护时返回 null
     */
    @Override
    public Fx67llDortmundOdds selectActiveOddsForCurrentUser(Long matchId) {
        requireMatchAccessible(matchId);
        int activeCount = fx67llDortmundOddsMapper.countActiveOddsByMatchId(matchId);
        if (activeCount > 1) {
            throw new ServiceException("该比赛存在多条有效倍率记录，请先调整至仅一条有效倍率！");
        }
        if (activeCount == 0) {
            return null;
        }
        Fx67llDortmundOdds odds = fx67llDortmundOddsMapper.selectActiveFx67llDortmundOddsByMatchId(matchId);
        // 比赛归属与倍率归属必须同时可访问，防止异常归档数据把他人倍率带到当前用户详情中。
        DortmundDataScope.requireAccessible(odds == null ? null : odds.getUserId(), "有效倍率记录不存在或没有访问权限！");
        return odds;
    }

    /**
     * 查询比赛记录列表
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 比赛记录
     */
    @Override
    public List<Fx67llDortmundBasicMatch> selectFx67llDortmundBasicMatchList(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        return fx67llDortmundBasicMatchMapper.selectFx67llDortmundBasicMatchList(fx67llDortmundBasicMatch);
    }

    /**
     * 按当前用户数据范围查询比赛记录列表。
     * <p>普通用户强制按本人 user_id 过滤，全部数据权限角色保留其显式筛选条件。</p>
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 当前用户可访问的比赛集合
     */
    @Override
    public List<Fx67llDortmundBasicMatch> selectFx67llDortmundBasicMatchListForCurrentUser(
            Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        Long ownerUserId = DortmundDataScope.ownerFilterForCurrentUser();
        if (ownerUserId != null) {
            fx67llDortmundBasicMatch.setUserId(ownerUserId);
        }
        return fx67llDortmundBasicMatchMapper.selectFx67llDortmundBasicMatchList(fx67llDortmundBasicMatch);
    }

    /**
     * 新增比赛记录
     * <p>
     * AI 分析次数只由服务端维护，客户端提交的值一律忽略；
     * 支持通过 newSeason、newHomeTeam、newAwayTeam 当场新建赛季和球队，与比赛同一事务写入，任一步失败全部回滚；
     * 支持通过 newOdds 同一事务创建首条有效倍率记录
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertFx67llDortmundBasicMatch(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        if (fx67llDortmundBasicMatch.getNewOdds() != null
                && fx67llDortmundBasicMatch.getNewOdds().getNewMatch() != null) {
            throw new ServiceException("新倍率记录不能继续嵌套新增比赛！");
        }
        checkMatchScalarFields(fx67llDortmundBasicMatch);
        resolveNewSeasonAndTeams(fx67llDortmundBasicMatch);
        checkMatchFields(fx67llDortmundBasicMatch);
        fx67llDortmundBasicMatch.setAnalysisCount(null);
        fx67llDortmundBasicMatch.setUserId(SecurityUtils.getUserId());
        fx67llDortmundBasicMatch.setCreateBy(SecurityUtils.getUsername());
        fx67llDortmundBasicMatch.setCreateTime(DateUtils.getNowDate());
        fx67llDortmundBasicMatch.setDelFlag("0");
        try {
            int rows = fx67llDortmundBasicMatchMapper.insertFx67llDortmundBasicMatch(fx67llDortmundBasicMatch);
            if (rows > 0) {
                if (fx67llDortmundBasicMatch.getNewOdds() != null) {
                    insertInitialOdds(fx67llDortmundBasicMatch.getNewOdds(), fx67llDortmundBasicMatch.getMatchId());
                }
                insertNewInfoPoints(fx67llDortmundBasicMatch);
            }
            return rows;
        } catch (DuplicateKeyException e) {
            throw new ServiceException("比赛编码已存在，或该赛季、主队、客队和开赛时间已存在对应比赛，请改选已有比赛！");
        }
    }

    /**
     * 修改比赛记录
     * <p>
     * AI 分析次数只由服务端维护，客户端提交的值一律忽略；
     * 比赛编码创建后不允许修改；
     * newSeason、newHomeTeam、newAwayTeam、newOdds 只允许出现在新增请求中，修改时携带即拒绝
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateFx67llDortmundBasicMatch(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        if (fx67llDortmundBasicMatch.getMatchId() == null) {
            throw new ServiceException("比赛主键不能为空！");
        }
        if (fx67llDortmundBasicMatch.getNewSeason() != null || fx67llDortmundBasicMatch.getNewHomeTeam() != null
                || fx67llDortmundBasicMatch.getNewAwayTeam() != null || fx67llDortmundBasicMatch.getNewOdds() != null
                || fx67llDortmundBasicMatch.getNewInfoPoints() != null) {
            throw new ServiceException("修改比赛不支持当场新建赛季、球队或倍率记录，请改选已有记录！");
        }
        Fx67llDortmundBasicMatch oldMatch = fx67llDortmundBasicMatchMapper
                .selectFx67llDortmundBasicMatchByMatchId(fx67llDortmundBasicMatch.getMatchId());
        if (oldMatch == null) {
            throw new ServiceException("比赛记录不存在或没有访问权限！");
        }
        DortmundDataScope.requireAccessible(oldMatch.getUserId(), "比赛记录不存在或没有访问权限！");
        String matchCode = fx67llDortmundBasicMatch.getMatchCode();
        if (matchCode == null || matchCode.trim().isEmpty()) {
            fx67llDortmundBasicMatch.setMatchCode(oldMatch.getMatchCode());
        } else if (!Objects.equals(oldMatch.getMatchCode(), matchCode.trim())) {
            throw new ServiceException("比赛编码创建后不允许修改！");
        } else {
            fx67llDortmundBasicMatch.setMatchCode(matchCode.trim());
        }
        checkMatchFields(fx67llDortmundBasicMatch);
        // 常规赛果和倍率赛果都属于赛果事实；任一变化都需要失效摘要与历史核验结论。
        boolean matchResultChanged = !Objects.equals(oldMatch.getMatchResult(), fx67llDortmundBasicMatch.getMatchResult())
                || !Objects.equals(oldMatch.getOddsResult(), fx67llDortmundBasicMatch.getOddsResult());
        fx67llDortmundBasicMatch.setAnalysisCount(null);
        // 归属与创建审计只允许由服务端维护，防止客户端通过修改请求转移数据或篡改创建信息。
        fx67llDortmundBasicMatch.setUserId(oldMatch.getUserId());
        fx67llDortmundBasicMatch.setCreateBy(oldMatch.getCreateBy());
        fx67llDortmundBasicMatch.setCreateTime(oldMatch.getCreateTime());
        fx67llDortmundBasicMatch.setDelFlag(oldMatch.getDelFlag());
        fx67llDortmundBasicMatch.setUpdateBy(SecurityUtils.getUsername());
        fx67llDortmundBasicMatch.setUpdateTime(DateUtils.getNowDate());
        try {
            int rows = fx67llDortmundBasicMatchMapper.updateFx67llDortmundBasicMatch(fx67llDortmundBasicMatch);
            if (rows > 0 && matchResultChanged) {
                fx67llDortmundPlanMapper.markSummaryUpdateByMatchId(fx67llDortmundBasicMatch.getMatchId());
                // 赛果被补录或修正后，引用该比赛的历史核验结论不再可信，统一回到未核验等待人工复核。
                fx67llDortmundReturnCombinationMapper.resetVerificationByMatchId(
                        fx67llDortmundBasicMatch.getMatchId(), SecurityUtils.getUsername());
            }
            return rows;
        } catch (DuplicateKeyException e) {
            throw new ServiceException("该赛季、主队、客队和开赛时间已存在对应比赛，请改选已有比赛！");
        }
    }

    /**
     * APP 端只更新常规赛果和倍率赛果。
     * <p>
     * 移动端不允许通过本接口修改比赛编排字段，避免表单不完整时覆盖赛季、主客队或开赛时间。
     * 两个赛果均按 Web 端相同规则校验和标准化；任一结果变化时，将关联方案标记为摘要待刷新，
     * 并把引用该比赛的回报组合核验结论重置为未核验，保证下游统计不会继续使用过期事实。
     * </p>
     *
     * @param matchId     比赛记录主键
     * @param matchResult 常规赛果，可为空表示清除
     * @param oddsResult  倍率赛果，可为空表示清除
     * @return 更新条数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateMatchResultsForApp(Long matchId, String matchResult, String oddsResult) {
        if (matchId == null) {
            throw new ServiceException("比赛主键不能为空！");
        }
        Fx67llDortmundBasicMatch oldMatch = requireMatchAccessible(matchId);
        String normalizedMatchResult = DortmundFieldValidator.validateEnum(
                matchResult, "比赛结果", false, "0", "1", "2");
        String normalizedOddsResult = normalizeOddsResult(oddsResult);
        boolean resultChanged = !Objects.equals(oldMatch.getMatchResult(), normalizedMatchResult)
                || !Objects.equals(oldMatch.getOddsResult(), normalizedOddsResult);

        int rows = fx67llDortmundBasicMatchMapper.updateMatchResultsForApp(
                matchId, normalizedMatchResult, normalizedOddsResult, SecurityUtils.getUsername());
        if (rows > 0 && resultChanged) {
            fx67llDortmundPlanMapper.markSummaryUpdateByMatchId(matchId);
            fx67llDortmundReturnCombinationMapper.resetVerificationByMatchId(
                    matchId, SecurityUtils.getUsername());
        }
        return rows;
    }

    /**
     * 批量删除比赛记录
     * <p>
     * 删除前按主键升序锁定整批比赛及其全部倍率，并在同一事务内完成依赖预检：只要任一比赛被回报组合、
     * 回报证据、信息点或方案计划引用，整批拒绝删除并返回按类型拆分的数量。无业务硬引用时，允许
     * 连同当前有效倍率一起原子清理后删除比赛，解决“有效倍率不能删、比赛又因倍率不能删”的闭环。
     * </p>
     *
     * @param matchIds 需要删除的比赛记录主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteFx67llDortmundBasicMatchByMatchIds(Long[] matchIds) {
        List<Long> orderedMatchIds = normalizeMatchIdsForDelete(matchIds);
        if (orderedMatchIds.isEmpty()) {
            return 0;
        }
        List<MatchDeletePreparation> preparations = new ArrayList<>();
        List<String> blockedMessages = new ArrayList<>();
        for (Long matchId : orderedMatchIds) {
            Fx67llDortmundBasicMatch match = requireMatchAccessible(matchId);
            if (fx67llDortmundBasicMatchMapper.selectMatchIdForUpdate(matchId) == null) {
                throw new ServiceException("比赛记录不存在或已删除！");
            }
            MatchDeletePreparation preparation = prepareMatchDeletion(match);
            preparations.add(preparation);
            if (preparation.blockedMessage != null) {
                blockedMessages.add(preparation.blockedMessage);
            }
        }
        if (!blockedMessages.isEmpty()) {
            throw new ServiceException("以下比赛存在业务引用，不能删除：" + String.join("；", blockedMessages));
        }
        for (MatchDeletePreparation preparation : preparations) {
            if (!preparation.oddsIds.isEmpty()) {
                fx67llDortmundOddsMapper.deleteFx67llDortmundOddsByMatchId(preparation.matchId);
            }
        }
        return fx67llDortmundBasicMatchMapper.deleteFx67llDortmundBasicMatchByMatchIds(
                orderedMatchIds.toArray(new Long[0]));
    }

    /**
     * 删除比赛记录信息
     * <p>单条删除复用批量删除的锁、依赖预检和事务规则，保证与批量入口行为一致。</p>
     *
     * @param matchId 比赛记录主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteFx67llDortmundBasicMatchByMatchId(Long matchId) {
        if (matchId == null) {
            throw new ServiceException("比赛主键不能为空！");
        }
        return deleteFx67llDortmundBasicMatchByMatchIds(new Long[] { matchId });
    }

    /**
     * 批量导入确认后的 JSON 比赛条目。
     * <p>先解析全部条目再写库，一次性返回所有序号错误，避免事务中部分成功造成用户误以为导入完整。
     * 赛季、球队及其他可见比赛均在当前登录用户的数据范围内解析。</p>
     *
     * @param rows 前端预览并勾选的业务交换行
     * @return 导入成功条数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importFx67llDortmundBasicMatchJson(List<Fx67llDortmundBasicMatchExcel> rows) {
        return importFx67llDortmundBasicMatchRows(rows);
    }

    /**
     * 批量导入既有比赛的赛果和倍率记录。
     * <p>matchCode 是唯一定位依据；未出现、null 或空白的赛果字段保持原值，当前接口不提供清空能力。
     * 倍率记录复用倍率服务执行六类数值、权重和当前有效版本校验，任一失败整批回滚。</p>
     *
     * @param rows 用户确认写入的比赛结果条目
     * @return 导入成功条数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importFx67llDortmundBasicMatchResultJson(List<Fx67llDortmundBasicMatchExcel> rows) {
        MatchResultImportPreparation preparation = prepareMatchResultImportRows(rows);
        if (!preparation.errors.isEmpty()) {
            throw new ServiceException("比赛结果导入校验失败：" + String.join("；", preparation.errors));
        }

        int imported = 0;
        for (PreparedResultImport row : preparation.prepared) {
            int updated = 0;
            if (row.matchResultProvided || row.multiplierResultProvided) {
                updated = fx67llDortmundBasicMatchMapper.updateMatchResultsForImport(
                        row.match.getMatchId(), row.matchResult, row.multiplierResult,
                        SecurityUtils.getUsername());
            }
            if (updated > 0 && row.resultChanged) {
                fx67llDortmundPlanMapper.markSummaryUpdateByMatchId(row.match.getMatchId());
                fx67llDortmundReturnCombinationMapper.resetVerificationByMatchId(
                        row.match.getMatchId(), SecurityUtils.getUsername());
            }
            // 赛果补录只处理用户显式提供的倍率记录，不自动生成默认版本。
            insertImportedMultipliers(row.match, row.multipliers, row.rowNumber, false);
            imported++;
        }
        return imported;
    }

    /**
     * 只读校验既有比赛的赛果与倍率记录，不触发任何更新或失效动作。
     */
    @Override
    public Fx67llDortmundMatchImportValidationResult validateFx67llDortmundBasicMatchResultJson(
            List<Fx67llDortmundBasicMatchExcel> rows) {
        try {
            MatchResultImportPreparation preparation = prepareMatchResultImportRows(rows);
            return buildValidationResult(preparation.rowErrors, null, null);
        } catch (ServiceException e) {
            return buildGlobalValidationFailure(rows, e.getMessage());
        }
    }

    /**
     * 准备既有比赛的赛果与倍率导入，验证和正式写入共用本方法。
     * <p>逐行异常只记录到对应行，不中断其他行校验；正式导入在任何行失败时统一拒绝整批。</p>
     */
    private MatchResultImportPreparation prepareMatchResultImportRows(List<Fx67llDortmundBasicMatchExcel> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new ServiceException("导入文件中没有可处理的数据！");
        }
        if (rows.size() > MAX_IMPORT_ROWS) {
            throw new ServiceException("单次最多导入" + MAX_IMPORT_ROWS + "条比赛结果！");
        }

        List<Fx67llDortmundBasicMatch> accessibleMatches = selectFx67llDortmundBasicMatchListForCurrentUser(
                new Fx67llDortmundBasicMatch());
        Map<String, Fx67llDortmundBasicMatch> matchByCode = new HashMap<>();
        for (Fx67llDortmundBasicMatch match : accessibleMatches) {
            String code = trim(match.getMatchCode());
            if (code != null) {
                matchByCode.put(code, match);
            }
        }

        List<String> errors = new ArrayList<>();
        List<List<String>> rowErrors = new ArrayList<>();
        List<PreparedResultImport> prepared = new ArrayList<>();
        Set<String> importCodes = new HashSet<>();
        for (int index = 0; index < rows.size(); index++) {
            int rowNumber = index + 1;
            Fx67llDortmundBasicMatchExcel row = rows.get(index);
            List<String> currentRowErrors = new ArrayList<>();
            rowErrors.add(currentRowErrors);
            try {
                if (row == null) {
                    throw new ServiceException("数据行不能为空");
                }
                String matchCode = trim(row.getMatchCode());
                if (matchCode == null) {
                    throw new ServiceException("比赛编码不能为空");
                }
                if (!importCodes.add(matchCode)) {
                    throw new ServiceException("同一文件内比赛编码“" + matchCode + "”重复");
                }
                Fx67llDortmundBasicMatch match = matchByCode.get(matchCode);
                if (match == null) {
                    throw new ServiceException("未找到当前账号可维护的比赛编码“" + matchCode + "”");
                }

                boolean matchResultProvided = trim(row.getMatchResult()) != null;
                String rawMultiplierResult = trim(row.getOddsResult()) != null
                        ? row.getOddsResult() : row.getMultiplierResult();
                boolean multiplierResultProvided = trim(rawMultiplierResult) != null;
                String normalizedMatchResult = matchResultProvided
                        ? DortmundFieldValidator.validateEnum(row.getMatchResult(), "比赛结果", false,
                                "0", "1", "2")
                        : null;
                String normalizedMultiplierResult = multiplierResultProvided
                        ? normalizeOddsResult(rawMultiplierResult) : null;
                List<Fx67llDortmundMatchMultiplierImport> multipliers = row.getMultipliers() == null
                        ? Collections.emptyList() : row.getMultipliers();
                checkImportMultiplierCount(multipliers);
                validateImportedMultipliers(match, multipliers, rowNumber);

                boolean resultChanged = (matchResultProvided
                        && !Objects.equals(match.getMatchResult(), normalizedMatchResult))
                        || (multiplierResultProvided
                                && !Objects.equals(match.getOddsResult(), normalizedMultiplierResult));
                if (!resultChanged && multipliers.isEmpty()) {
                    throw new ServiceException("赛果没有变化，且未提供倍率记录");
                }
                prepared.add(new PreparedResultImport(match, rowNumber, matchResultProvided,
                        normalizedMatchResult, multiplierResultProvided, normalizedMultiplierResult,
                        multipliers, resultChanged));
            } catch (ServiceException e) {
                String message = "第" + rowNumber + "条：" + e.getMessage();
                errors.add(message);
                currentRowErrors.add(e.getMessage());
            }
        }
        return new MatchResultImportPreparation(prepared, rowErrors, errors);
    }

    /**
     * 将逐行错误转换成前端可直接消费的校验结果。
     */
    private Fx67llDortmundMatchImportValidationResult buildValidationResult(List<List<String>> rowErrors,
            Long seasonId, String seasonName) {
        return buildValidationResult(rowErrors, seasonId, seasonName, null, null, null, null);
    }

    /**
     * 将逐行错误与球队匹配建议转换成前端可直接消费的校验结果。
     * <p>相似球队仅通过候选字段返回，行本身仍保持无效，避免只读校验被误认为自动采用。</p>
     */
    private Fx67llDortmundMatchImportValidationResult buildValidationResult(List<List<String>> rowErrors,
            Long seasonId, String seasonName,
            List<Fx67llDortmundMatchImportValidationResult.TeamMatch> homeTeamCandidates,
            List<Fx67llDortmundMatchImportValidationResult.TeamMatch> awayTeamCandidates,
            List<Boolean> homeTeamMatched, List<Boolean> awayTeamMatched) {
        List<List<String>> safeRowErrors = rowErrors == null ? Collections.<List<String>>emptyList() : rowErrors;
        Fx67llDortmundMatchImportValidationResult result = new Fx67llDortmundMatchImportValidationResult();
        List<Fx67llDortmundMatchImportValidationResult.Row> rows = new ArrayList<>();
        int validCount = 0;
        for (int index = 0; index < safeRowErrors.size(); index++) {
            List<String> errors = safeRowErrors.get(index) == null
                    ? Collections.<String>emptyList() : new ArrayList<>(safeRowErrors.get(index));
            boolean valid = errors.isEmpty();
            if (valid) {
                validCount++;
            }
            Fx67llDortmundMatchImportValidationResult.Row resultRow =
                    new Fx67llDortmundMatchImportValidationResult.Row(index + 1, valid, errors);
            resultRow.setHomeTeamMatched(getBooleanAt(homeTeamMatched, index));
            resultRow.setAwayTeamMatched(getBooleanAt(awayTeamMatched, index));
            resultRow.setHomeTeamMatch(getTeamCandidateAt(homeTeamCandidates, index));
            resultRow.setAwayTeamMatch(getTeamCandidateAt(awayTeamCandidates, index));
            rows.add(resultRow);
        }
        result.setTotalCount(safeRowErrors.size());
        result.setValidCount(validCount);
        result.setInvalidCount(safeRowErrors.size() - validCount);
        result.setSeasonId(seasonId);
        result.setSeasonName(seasonName);
        result.setRows(rows);
        return result;
    }

    /**
     * 安全读取可选的逐行布尔值，供只读校验兼容比赛结果导入。
     */
    private boolean getBooleanAt(List<Boolean> values, int index) {
        return values != null && index >= 0 && index < values.size() && Boolean.TRUE.equals(values.get(index));
    }

    /**
     * 安全读取可选的逐行球队候选，供只读校验兼容比赛结果导入。
     */
    private Fx67llDortmundMatchImportValidationResult.TeamMatch getTeamCandidateAt(
            List<Fx67llDortmundMatchImportValidationResult.TeamMatch> candidates, int index) {
        return candidates != null && index >= 0 && index < candidates.size() ? candidates.get(index) : null;
    }

    /**
     * 构造整批级失败结果；仍然返回所有行，便于前端保留预览并提示修正。
     */
    private Fx67llDortmundMatchImportValidationResult buildGlobalValidationFailure(
            List<Fx67llDortmundBasicMatchExcel> rows, String message) {
        List<List<String>> rowErrors = new ArrayList<>();
        if (rows != null) {
            for (int index = 0; index < rows.size(); index++) {
                rowErrors.add(Collections.singletonList(message));
            }
        }
        Fx67llDortmundMatchImportValidationResult result = buildValidationResult(rowErrors, null, null);
        result.setGlobalError(message);
        return result;
    }

    /**
     * 不写库地校验比赛导入附带的倍率记录，复用与倍率服务一致字段规则。
     */
    private void validateImportedMultipliers(Fx67llDortmundBasicMatch match,
            List<Fx67llDortmundMatchMultiplierImport> multipliers, int rowNumber) {
        if (multipliers == null || multipliers.isEmpty()) {
            return;
        }
        if (match.getMatchId() != null && !"0".equals(trim(match.getDelFlag()))) {
            throw new ServiceException("比赛已删除，不能导入倍率记录");
        }
        if (!"0".equals(trim(match.getMatchStatus()))) {
            throw new ServiceException("关闭状态的比赛不能导入倍率记录");
        }
        for (int index = 0; index < multipliers.size(); index++) {
            try {
                Fx67llDortmundOdds odds = buildImportedOdds(multipliers.get(index), match.getMatchId(), index);
                checkInitialOddsFields(odds);
            } catch (ServiceException e) {
                throw new ServiceException("第" + (index + 1) + "条倍率记录无效：" + e.getMessage());
            }
        }
    }

    /**
     * 校验导入倍率记录数量，避免异常 JSON 在单事务内无限放大。
     */
    private void checkImportMultiplierCount(List<Fx67llDortmundMatchMultiplierImport> multipliers) {
        if (multipliers == null || multipliers.isEmpty()) {
            return;
        }
        if (multipliers.size() > MAX_MULTIPLIERS_PER_MATCH) {
            throw new ServiceException("单场比赛最多导入" + MAX_MULTIPLIERS_PER_MATCH + "条倍率记录");
        }
        for (Fx67llDortmundMatchMultiplierImport multiplier : multipliers) {
            if (multiplier == null) {
                throw new ServiceException("倍率记录不能为空");
            }
        }
    }

    /**
     * 将一组导入倍率记录转换为现有倍率服务可校验的业务对象并写入。
     */
    private void insertImportedMultipliers(Fx67llDortmundBasicMatch match,
            List<Fx67llDortmundMatchMultiplierImport> multipliers, int rowNumber,
            boolean createDefaultWhenEmpty) {
        if (multipliers == null || multipliers.isEmpty()) {
            if (createDefaultWhenEmpty) {
                insertDefaultImportedOdds(match);
            }
            return;
        }
        for (int index = 0; index < multipliers.size(); index++) {
            Fx67llDortmundMatchMultiplierImport source = multipliers.get(index);
            try {
                fx67llDortmundOddsService.insertFx67llDortmundOdds(
                        buildImportedOdds(source, match.getMatchId(), index));
            } catch (ServiceException e) {
                throw new ServiceException("第" + rowNumber + "条比赛的第" + (index + 1)
                        + "条倍率记录无效：" + e.getMessage());
            }
        }
    }

    /**
     * 比赛导入未携带倍率时补一条可直接用于回报组合的默认有效版本。
     * <p>六类倍率均设为 1、让分值设为 0，避免用户先手工补倍率才能创建组合；
     * 默认记录与导入比赛处于同一事务，任一写入失败仍整批回滚。</p>
     */
    private void insertDefaultImportedOdds(Fx67llDortmundBasicMatch match) {
        Date now = DateUtils.getNowDate();
        Fx67llDortmundOdds odds = new Fx67llDortmundOdds();
        odds.setMatchId(match.getMatchId());
        odds.setOddsCode(generateImportMultiplierCode(now));
        odds.setSourceTime(now);
        odds.setHandicapValue(BigDecimal.ZERO);
        odds.setHomeWinOdds(BigDecimal.ONE);
        odds.setDrawOdds(BigDecimal.ONE);
        odds.setAwayWinOdds(BigDecimal.ONE);
        odds.setHandicapHomeWinOdds(BigDecimal.ONE);
        odds.setHandicapDrawOdds(BigDecimal.ONE);
        odds.setHandicapAwayWinOdds(BigDecimal.ONE);
        odds.setActiveFlag("Y");
        fx67llDortmundOddsService.insertFx67llDortmundOdds(odds);
    }

    /**
     * 构造导入倍率对象；编码、来源时间和有效状态缺失时使用安全默认值。
     */
    private Fx67llDortmundOdds buildImportedOdds(Fx67llDortmundMatchMultiplierImport source,
            Long matchId, int index) {
        Date now = DateUtils.getNowDate();
        Date sourceTime = source.getSourceTime() == null ? now : source.getSourceTime();
        String multiplierCode = trim(source.getMultiplierCode());
        if (multiplierCode == null) {
            multiplierCode = generateImportMultiplierCode(sourceTime);
        }

        Fx67llDortmundOdds odds = new Fx67llDortmundOdds();
        odds.setMatchId(matchId);
        odds.setOddsCode(multiplierCode);
        odds.setSourceTime(sourceTime);
        odds.setHandicapValue(source.getHandicapValue());
        odds.setHomeWinOdds(source.getHomeWinMultiplier());
        odds.setDrawOdds(source.getDrawMultiplier());
        odds.setAwayWinOdds(source.getAwayWinMultiplier());
        odds.setHandicapHomeWinOdds(source.getHandicapHomeWinMultiplier());
        odds.setHandicapDrawOdds(source.getHandicapDrawMultiplier());
        odds.setHandicapAwayWinOdds(source.getHandicapAwayWinMultiplier());
        odds.setHomeWinWeight(source.getHomeWinWeight());
        odds.setDrawWeight(source.getDrawWeight());
        odds.setAwayWinWeight(source.getAwayWinWeight());
        odds.setHandicapHomeWinWeight(source.getHandicapHomeWinWeight());
        odds.setHandicapDrawWeight(source.getHandicapDrawWeight());
        odds.setHandicapAwayWinWeight(source.getHandicapAwayWinWeight());
        odds.setActiveFlag(normalizeImportActiveFlag(source.getActiveFlag(), index));
        odds.setOddsRemark(source.getMultiplierRemark());
        return odds;
    }

    /**
     * 缺省时仅首条导入记录作为当前有效版本，其余保留为历史版本。
     */
    private String normalizeImportActiveFlag(String value, int index) {
        String normalized = trim(value);
        if (normalized == null) {
            return index == 0 ? "Y" : "N";
        }
        String upper = normalized.toUpperCase(Locale.ROOT);
        if ("Y".equals(upper) || "1".equals(upper) || "TRUE".equals(upper)) {
            return "Y";
        }
        if ("N".equals(upper) || "0".equals(upper) || "FALSE".equals(upper)) {
            return "N";
        }
        throw new ServiceException("倍率记录有效状态只能为 Y 或 N");
    }

    /**
     * 生成与前端自动编码同规则的导入倍率编码。
     * <p>固定结构为 ODDS-yyyyMMdd-XXXXXX，后缀为六位大写字母或数字，
     * 全局唯一性仍由数据库唯一索引兜底。</p>
     */
    private String generateImportMultiplierCode(Date sourceTime) {
        String datePart = DateUtils.parseDateToStr("yyyyMMdd", sourceTime);
        StringBuilder suffix = new StringBuilder(6);
        for (int index = 0; index < 6; index++) {
            suffix.append(MULTIPLIER_CODE_ALPHABET[
                    MULTIPLIER_CODE_RANDOM.nextInt(MULTIPLIER_CODE_ALPHABET.length)]);
        }
        return "ODDS-" + datePart + "-" + suffix;
    }

    /**
     * 比赛导入公共实现。
     *
     * @param rows 待导入行
     * @return 导入成功条数
     */
    private int importFx67llDortmundBasicMatchRows(List<Fx67llDortmundBasicMatchExcel> rows) {
        // 正式写入只接受精确编码/名称；模糊候选必须由前端确认后改写为正式编码，避免静默替用户采用。
        MatchImportPreparation preparation = prepareMatchImportRows(rows, false);
        if (!preparation.errors.isEmpty()) {
            throw new ServiceException("比赛导入校验失败：" + String.join("；", preparation.errors));
        }

        int imported = 0;
        for (PreparedMatchImport row : preparation.prepared) {
            int inserted = insertFx67llDortmundBasicMatch(row.match);
            imported += inserted;
            if (inserted > 0) {
                // 批量新增比赛时，未提供倍率也补默认有效版本，保证可立即创建回报组合。
                insertImportedMultipliers(row.match, row.multipliers, row.rowNumber, true);
            }
        }
        return imported;
    }

    /**
     * 只读校验比赛记录 JSON，不写入比赛或倍率数据。
     */
    @Override
    public Fx67llDortmundMatchImportValidationResult validateFx67llDortmundBasicMatchJson(
            List<Fx67llDortmundBasicMatchExcel> rows) {
        try {
            // 只读校验在精确匹配失败后追加名称相似候选，不改变任何队伍引用或写入状态。
            MatchImportPreparation preparation = prepareMatchImportRows(rows, true);
            Fx67llDortmundBasicSeason season = preparation.season;
            return buildValidationResult(preparation.rowErrors, season.getSeasonId(), season.getSeasonName(),
                    preparation.homeTeamCandidates, preparation.awayTeamCandidates,
                    preparation.homeTeamMatched, preparation.awayTeamMatched);
        } catch (ServiceException e) {
            return buildGlobalValidationFailure(rows, e.getMessage());
        }
    }

    /**
     * 准备比赛记录导入，验证和正式写入共用本方法。
     * <p>所有行统一采用当前账号可见、未删除且按赛季排序首条的赛季，输入中的 seasonName
     * 只作为来源标签，不参与赛季查找。逐行失败不会中断其他行校验。</p>
     */
    private MatchImportPreparation prepareMatchImportRows(List<Fx67llDortmundBasicMatchExcel> rows,
            boolean allowFuzzyTeamMatch) {
        if (rows == null || rows.isEmpty()) {
            throw new ServiceException("导入文件中没有可处理的数据！");
        }
        if (rows.size() > MAX_IMPORT_ROWS) {
            throw new ServiceException("单次最多导入" + MAX_IMPORT_ROWS + "条比赛记录！");
        }

        Fx67llDortmundBasicSeason season = resolveImportSeason();
        List<Fx67llDortmundBasicTeam> teams = fx67llDortmundBasicTeamService
                .selectFx67llDortmundBasicTeamListForCurrentUser(new Fx67llDortmundBasicTeam());
        // 比赛编码和“赛季 + 主客队 + 开赛时间”在数据库均为全局唯一，
        // 因此重复校验必须读取全量比赛，不能只检查当前用户自己的数据。
        List<Fx67llDortmundBasicMatch> existingMatches = fx67llDortmundBasicMatchMapper
                .selectFx67llDortmundBasicMatchList(new Fx67llDortmundBasicMatch());

        Set<String> existingCodes = new HashSet<>();
        Set<String> existingBusinessKeys = new HashSet<>();
        for (Fx67llDortmundBasicMatch match : existingMatches) {
            if (match.getMatchCode() != null) {
                existingCodes.add(match.getMatchCode().trim());
            }
            existingBusinessKeys.add(buildMatchBusinessKey(match.getSeasonId(), match.getHomeTeamId(),
                    match.getAwayTeamId(), match.getMatchTime()));
        }

        List<String> errors = new ArrayList<>();
        List<List<String>> rowErrors = new ArrayList<>();
        List<PreparedMatchImport> prepared = new ArrayList<>();
        List<Fx67llDortmundMatchImportValidationResult.TeamMatch> homeTeamCandidates = new ArrayList<>();
        List<Fx67llDortmundMatchImportValidationResult.TeamMatch> awayTeamCandidates = new ArrayList<>();
        List<Boolean> homeTeamMatched = new ArrayList<>();
        List<Boolean> awayTeamMatched = new ArrayList<>();
        Set<String> importCodes = new HashSet<>();
        Set<String> importBusinessKeys = new HashSet<>();
        for (int index = 0; index < rows.size(); index++) {
            int rowNumber = index + 1;
            Fx67llDortmundBasicMatchExcel row = rows.get(index);
            List<String> currentRowErrors = new ArrayList<>();
            rowErrors.add(currentRowErrors);
            Fx67llDortmundMatchImportValidationResult.TeamMatch homeTeamCandidate = null;
            Fx67llDortmundMatchImportValidationResult.TeamMatch awayTeamCandidate = null;
            boolean homeMatched = false;
            boolean awayMatched = false;
            try {
                if (row == null) {
                    throw new ServiceException("数据行不能为空");
                }
                TeamResolution homeResolution = resolveImportTeam(teams, row.getHomeTeamCode(),
                        row.getHomeTeamName(), "主队", allowFuzzyTeamMatch);
                TeamResolution awayResolution = resolveImportTeam(teams, row.getAwayTeamCode(),
                        row.getAwayTeamName(), "客队", allowFuzzyTeamMatch);
                homeTeamCandidate = homeResolution.candidate;
                awayTeamCandidate = awayResolution.candidate;
                homeMatched = homeResolution.team != null;
                awayMatched = awayResolution.team != null;
                List<String> teamErrors = new ArrayList<>();
                if (!homeMatched) {
                    teamErrors.add(homeResolution.error);
                }
                if (!awayMatched) {
                    teamErrors.add(awayResolution.error);
                }
                if (!teamErrors.isEmpty()) {
                    throw new ServiceException(String.join("；", teamErrors));
                }

                Fx67llDortmundBasicMatch match = resolveMatchImportRow(row, season,
                        homeResolution.team, awayResolution.team, existingCodes, importCodes);
                String businessKey = buildMatchBusinessKey(match.getSeasonId(), match.getHomeTeamId(),
                        match.getAwayTeamId(), match.getMatchTime());
                if (existingBusinessKeys.contains(businessKey)) {
                    throw new ServiceException("该赛季、主客队和开赛时间已存在比赛，请勿重复导入");
                }
                if (!importBusinessKeys.add(businessKey)) {
                    throw new ServiceException("同一文件内存在重复的赛季、主客队和开赛时间");
                }
                List<Fx67llDortmundMatchMultiplierImport> multipliers = row.getMultipliers() == null
                        ? Collections.emptyList() : row.getMultipliers();
                checkImportMultiplierCount(multipliers);
                validateImportedMultipliers(match, multipliers, rowNumber);
                prepared.add(new PreparedMatchImport(match, multipliers, rowNumber));
            } catch (ServiceException e) {
                String message = "第" + rowNumber + "条：" + e.getMessage();
                errors.add(message);
                currentRowErrors.add(e.getMessage());
            }
            homeTeamCandidates.add(homeTeamCandidate);
            awayTeamCandidates.add(awayTeamCandidate);
            homeTeamMatched.add(homeMatched);
            awayTeamMatched.add(awayMatched);
        }
        return new MatchImportPreparation(season, prepared, rowErrors, errors, homeTeamCandidates,
                awayTeamCandidates, homeTeamMatched, awayTeamMatched);
    }

    /**
     * 将一条 JSON 比赛数据解析为可写入的比赛对象。
     *
     * @param row JSON 比赛条目
     * @param season 本次导入统一采用的赛季
     * @param homeTeam 已精确解析的主队
     * @param awayTeam 已精确解析的客队
     * @param existingCodes 数据库已有比赛编码
     * @param importCodes 当前文件已占用比赛编码
     * @return 待写入比赛
     */
    private Fx67llDortmundBasicMatch resolveMatchImportRow(Fx67llDortmundBasicMatchExcel row,
            Fx67llDortmundBasicSeason season, Fx67llDortmundBasicTeam homeTeam,
            Fx67llDortmundBasicTeam awayTeam, Set<String> existingCodes, Set<String> importCodes) {
        if (row == null) {
            throw new ServiceException("数据行不能为空");
        }
        if (season == null || season.getSeasonId() == null) {
            throw new ServiceException("当前账号没有可用赛季，请先在赛季管理中创建赛季");
        }
        if (row.getMatchTime() == null) {
            throw new ServiceException("比赛开球时间不能为空");
        }

        if (Objects.equals(homeTeam.getTeamId(), awayTeam.getTeamId())) {
            throw new ServiceException("主队和客队不能是同一支球队");
        }

        String matchCode = trim(row.getMatchCode());
        if (matchCode == null) {
            matchCode = generateImportMatchCode(row.getMatchTime(), existingCodes, importCodes);
        } else if (existingCodes.contains(matchCode) || importCodes.contains(matchCode)) {
            throw new ServiceException("比赛编码“" + matchCode + "”已存在");
        }
        importCodes.add(matchCode);

        Fx67llDortmundBasicMatch match = new Fx67llDortmundBasicMatch();
        match.setMatchCode(matchCode);
        match.setSeasonId(season.getSeasonId());
        match.setHomeTeamId(homeTeam.getTeamId());
        match.setAwayTeamId(awayTeam.getTeamId());
        match.setMatchTime(row.getMatchTime());
        match.setMatchVenue(trim(row.getMatchVenue()) == null ? homeTeam.getTeamVenue() : trim(row.getMatchVenue()));
        match.setMatchStatus(trim(row.getMatchStatus()) == null ? "0" : trim(row.getMatchStatus()));
        match.setMatchResult(trim(row.getMatchResult()));
        match.setOddsResult(trim(row.getOddsResult() != null ? row.getOddsResult() : row.getMultiplierResult()));
        match.setMatchRemark(trim(row.getMatchRemark()));
        // 提前执行与正式新增相同的标量校验，确保后端校验通过后不会在写入阶段因字段格式失败。
        checkMatchScalarFields(match);
        return match;
    }

    /**
     * 按完整名称查找当前用户可见赛季。
     */
    private Fx67llDortmundBasicSeason resolveImportSeason() {
        Fx67llDortmundBasicSeason query = new Fx67llDortmundBasicSeason();
        // 只选择未删除赛季，并沿用赛季列表的稳定排序：配置排序升序，同排序按创建时间和主键倒序。
        query.setDelFlag("0");
        List<Fx67llDortmundBasicSeason> seasons = fx67llDortmundBasicSeasonService
                .selectFx67llDortmundBasicSeasonListForCurrentUser(query);
        if (seasons != null) {
            for (Fx67llDortmundBasicSeason season : seasons) {
                if (season != null && season.getSeasonId() != null) {
                    return season;
                }
            }
        }
        throw new ServiceException("当前账号没有可用赛季，请先在赛季管理中创建赛季");
    }

    /**
     * 解析导入球队：先精确匹配，再按需生成唯一的第二轮相似候选。
     * <p>返回候选仅代表建议，不会改变正式匹配结果；调用方必须保持该行无效，
     * 直到用户采用候选或通过球队选择器写入真实编码。</p>
     */
    private TeamResolution resolveImportTeam(List<Fx67llDortmundBasicTeam> teams, String teamCode,
            String teamName, String label, boolean allowFuzzyTeamMatch) {
        String code = trim(teamCode);
        String name = trim(teamName);
        if (code == null && name == null) {
            return new TeamResolution(null, null, label + "编码或名称不能为空");
        }

        Fx67llDortmundBasicTeam matched = findExactTeam(teams, code, name, label);
        if (matched != null) {
            return new TeamResolution(matched, null, null);
        }

        Fx67llDortmundMatchImportValidationResult.TeamMatch candidate = null;
        if (allowFuzzyTeamMatch && name != null) {
            candidate = findBestTeamCandidate(teams, name);
        }
        if (candidate != null) {
            return new TeamResolution(null, candidate, label + "“" + name
                    + "”未精确匹配，已推荐唯一相似球队“" + candidate.getTeamName() + "”，请确认或手动选择");
        }

        String input = code == null ? name : code;
        String detail = code != null && name != null ? "（名称“" + name + "”）" : "";
        return new TeamResolution(null, null, "未找到" + label + "“" + input + "”" + detail);
    }

    /**
     * 严格按编码或完整名称查找球队；编码优先，名称命中多个不同球队时仍要求改用唯一编码。
     */
    private Fx67llDortmundBasicTeam findExactTeam(List<Fx67llDortmundBasicTeam> teams, String code,
            String name, String label) {
        Fx67llDortmundBasicTeam matched = null;
        if (teams != null) {
            for (Fx67llDortmundBasicTeam team : teams) {
                boolean matchedRow = code != null
                        ? code.equals(trim(team.getTeamCode()))
                        : matchesTeamName(team, name);
                if (!matchedRow) {
                    continue;
                }
                if (matched != null && !Objects.equals(matched.getTeamId(), team.getTeamId())) {
                    throw new ServiceException(label + "“" + (code == null ? name : code)
                            + "”匹配到多支球队，请改用唯一编码");
                }
                matched = team;
            }
        }
        return matched;
    }

    /**
     * 判断导入名称是否命中球队全称、简称、英文名或 team_remark 中的官方补充别名。
     * <p>补充别名格式为“球队命名补充：别名A，别名B”，命中后与标准名称一样视为完整匹配，
     * 不再要求用户二次采用候选。</p>
     */
    private boolean matchesTeamName(Fx67llDortmundBasicTeam team, String inputName) {
        if (team == null || inputName == null) {
            return false;
        }
        if (inputName.equals(trim(team.getTeamName())) || inputName.equals(trim(team.getTeamNameShort()))
                || inputName.equals(trim(team.getTeamNameEn()))) {
            return true;
        }
        for (String alias : parseTeamRemarkAliases(team.getTeamRemark())) {
            if (inputName.equals(alias)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析球队备注中的补充名称；未包含标准标签时返回空集合，避免把普通备注当作别名。
     */
    private List<String> parseTeamRemarkAliases(String teamRemark) {
        String remark = trim(teamRemark);
        if (remark == null) {
            return Collections.emptyList();
        }
        Matcher matcher = TEAM_REMARK_ALIAS_PREFIX.matcher(remark);
        if (!matcher.find()) {
            return Collections.emptyList();
        }
        String aliasText = remark.substring(matcher.end()).trim();
        if (aliasText.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> aliases = new ArrayList<>();
        for (String alias : TEAM_REMARK_ALIAS_SEPARATOR.split(aliasText)) {
            String trimmedAlias = trim(alias);
            if (trimmedAlias != null && !aliases.contains(trimmedAlias)) {
                aliases.add(trimmedAlias);
            }
        }
        return aliases;
    }

    /**
     * 在所有可见球队中返回唯一最高相似度候选；低于阈值或名称不可归一化时不返回建议。
     */
    private Fx67llDortmundMatchImportValidationResult.TeamMatch findBestTeamCandidate(
            List<Fx67llDortmundBasicTeam> teams, String inputName) {
        Fx67llDortmundBasicTeam bestTeam = null;
        double bestScore = 0D;
        if (teams != null) {
            for (Fx67llDortmundBasicTeam team : teams) {
                List<String> candidateNames = new ArrayList<>();
                candidateNames.add(team.getTeamName());
                candidateNames.add(team.getTeamNameShort());
                candidateNames.add(team.getTeamNameEn());
                candidateNames.addAll(parseTeamRemarkAliases(team.getTeamRemark()));
                double score = bestTeamNameSimilarity(inputName,
                        candidateNames.toArray(new String[0]));
                // 同分时保留列表首个候选，保证同一请求结果稳定；仍由用户二次确认后才采用。
                if (score > bestScore + 0.000001D) {
                    bestScore = score;
                    bestTeam = team;
                }
            }
        }
        if (bestTeam == null || bestScore < IMPORT_TEAM_FUZZY_MIN_SIMILARITY) {
            return null;
        }

        Fx67llDortmundMatchImportValidationResult.TeamMatch candidate =
                new Fx67llDortmundMatchImportValidationResult.TeamMatch();
        candidate.setTeamId(bestTeam.getTeamId());
        candidate.setTeamCode(bestTeam.getTeamCode());
        candidate.setTeamName(bestTeam.getTeamName());
        candidate.setTeamNameShort(bestTeam.getTeamNameShort());
        candidate.setTeamNameEn(bestTeam.getTeamNameEn());
        candidate.setTeamVenue(bestTeam.getTeamVenue());
        candidate.setTeamCountry(bestTeam.getTeamCountry());
        candidate.setInputName(inputName);
        candidate.setSimilarity(Math.round(bestScore * 10000D) / 10000D);
        candidate.setConfidence(bestScore >= 0.90D ? "高度相似" : "可能相似");
        return candidate;
    }

    /**
     * 取输入名称与球队全称、昵称、英文名归一化后的最高相似度。
     * <p>先去除空白、标点、全半角差异及通用俱乐部后缀；完全相同记 1，
     * 较短名称被较长名称完整包含时给予保底分，其余使用编辑距离比例。</p>
     */
    private double bestTeamNameSimilarity(String inputName, String... candidateNames) {
        String normalizedInput = normalizeTeamName(inputName);
        if (normalizedInput.isEmpty()) {
            return 0D;
        }
        double bestScore = 0D;
        for (String candidateName : candidateNames) {
            String normalizedCandidate = normalizeTeamName(candidateName);
            if (normalizedCandidate.isEmpty()) {
                continue;
            }
            if (normalizedInput.equals(normalizedCandidate)) {
                return 1D;
            }
            double score = levenshteinSimilarity(normalizedInput, normalizedCandidate);
            int shorterLength = Math.min(normalizedInput.length(), normalizedCandidate.length());
            if (shorterLength >= 2
                    && (normalizedInput.contains(normalizedCandidate)
                            || normalizedCandidate.contains(normalizedInput))) {
                score = Math.max(score, IMPORT_TEAM_FUZZY_CONTAINMENT_SIMILARITY);
            }
            bestScore = Math.max(bestScore, score);
        }
        return bestScore;
    }

    /**
     * 归一化球队名称，避免常见译名只差标点、大小写或“足球俱乐部”等通用后缀时无法推荐。
     */
    private String normalizeTeamName(String value) {
        String normalized = trim(value);
        if (normalized == null) {
            return "";
        }
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        normalized = TEAM_NAME_NOISE.matcher(normalized).replaceAll("");
        normalized = TEAM_NAME_CN_SUFFIX.matcher(normalized).replaceAll("");
        return TEAM_NAME_EN_SUFFIX.matcher(normalized).replaceAll("");
    }

    /**
     * 以编辑距离计算 0-1 相似度，中文和英文名称均按字符比较。
     */
    private double levenshteinSimilarity(String left, String right) {
        int leftLength = left.length();
        int rightLength = right.length();
        int maxLength = Math.max(leftLength, rightLength);
        if (maxLength == 0) {
            return 1D;
        }
        int[] previous = new int[rightLength + 1];
        int[] current = new int[rightLength + 1];
        for (int column = 0; column <= rightLength; column++) {
            previous[column] = column;
        }
        for (int row = 1; row <= leftLength; row++) {
            current[0] = row;
            for (int column = 1; column <= rightLength; column++) {
                int substitutionCost = left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1;
                current[column] = Math.min(Math.min(current[column - 1] + 1, previous[column] + 1),
                        previous[column - 1] + substitutionCost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return 1D - (double) previous[rightLength] / (double) maxLength;
    }

    /**
     * 生成全局唯一且不超过 23 个字符的比赛编码。
     */
    private String generateImportMatchCode(java.util.Date matchTime, Set<String> existingCodes, Set<String> importCodes) {
        String datePart = DateUtils.parseDateToStr("yyyyMMdd", matchTime);
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = "MATCH-" + datePart + "-" + String.format("%06d", MATCH_CODE_RANDOM.nextInt(1000000));
            if (!existingCodes.contains(candidate) && !importCodes.contains(candidate)) {
                return candidate;
            }
        }
        throw new ServiceException("自动生成比赛编码失败，请在文件中手工填写唯一编码");
    }

    /**
     * 构造比赛业务唯一键，用于在导入前检查文件内和数据库内重复。
     */
    private String buildMatchBusinessKey(Long seasonId, Long homeTeamId, Long awayTeamId, java.util.Date matchTime) {
        return (seasonId == null ? "" : seasonId) + "|" + (homeTeamId == null ? "" : homeTeamId) + "|"
                + (awayTeamId == null ? "" : awayTeamId) + "|"
                + (matchTime == null ? "" : DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", matchTime));
    }

    /**
     * 去除首尾空白，空串统一转换为 null。
     */
    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 读取并校验比赛归属。
     *
     * @param matchId 比赛记录主键
     * @return 当前用户可维护的比赛
     */
    private Fx67llDortmundBasicMatch requireMatchAccessible(Long matchId) {
        Fx67llDortmundBasicMatch match = fx67llDortmundBasicMatchMapper
                .selectFx67llDortmundBasicMatchByMatchId(matchId);
        if (match == null) {
            throw new ServiceException("比赛记录不存在或没有访问权限！");
        }
        DortmundDataScope.requireAccessible(match.getUserId(), "比赛记录不存在或没有访问权限！");
        return match;
    }

    /**
     * 处理当场新建的赛季和球队，将其主键回填到比赛记录
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     */
    private void resolveNewSeasonAndTeams(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        Fx67llDortmundBasicSeason newSeason = fx67llDortmundBasicMatch.getNewSeason();
        if (newSeason != null) {
            if (fx67llDortmundBasicMatch.getSeasonId() != null) {
                throw new ServiceException("不能同时选择已有赛季和当场新建赛季！");
            }
            fx67llDortmundBasicSeasonService.insertFx67llDortmundBasicSeason(newSeason);
            fx67llDortmundBasicMatch.setSeasonId(newSeason.getSeasonId());
        }
        Fx67llDortmundBasicTeam newHomeTeam = fx67llDortmundBasicMatch.getNewHomeTeam();
        if (newHomeTeam != null) {
            if (fx67llDortmundBasicMatch.getHomeTeamId() != null) {
                throw new ServiceException("不能同时选择已有主队和当场新建主队！");
            }
            fx67llDortmundBasicTeamService.insertFx67llDortmundBasicTeam(newHomeTeam);
            fx67llDortmundBasicMatch.setHomeTeamId(newHomeTeam.getTeamId());
        }
        Fx67llDortmundBasicTeam newAwayTeam = fx67llDortmundBasicMatch.getNewAwayTeam();
        if (newAwayTeam != null) {
            if (fx67llDortmundBasicMatch.getAwayTeamId() != null) {
                throw new ServiceException("不能同时选择已有客队和当场新建客队！");
            }
            fx67llDortmundBasicTeamService.insertFx67llDortmundBasicTeam(newAwayTeam);
            fx67llDortmundBasicMatch.setAwayTeamId(newAwayTeam.getTeamId());
        }
    }

    /**
     * 校验比赛归属与主客队字段
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     */
    private void checkMatchFields(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        checkMatchScalarFields(fx67llDortmundBasicMatch);
        if (fx67llDortmundBasicMatch.getSeasonId() == null) {
            throw new ServiceException("比赛所属赛季不能为空！");
        }
        if (fx67llDortmundBasicMatch.getHomeTeamId() == null || fx67llDortmundBasicMatch.getAwayTeamId() == null) {
            throw new ServiceException("比赛主队和客队不能为空！");
        }
        if (fx67llDortmundBasicMatch.getHomeTeamId().equals(fx67llDortmundBasicMatch.getAwayTeamId())) {
            throw new ServiceException("比赛主队和客队不能相同！");
        }
        if (fx67llDortmundBasicMatch.getMatchTime() == null) {
            throw new ServiceException("比赛开球时间不能为空！");
        }
        Fx67llDortmundBasicSeason season = fx67llDortmundBasicSeasonService.selectFx67llDortmundBasicSeasonBySeasonId(
                fx67llDortmundBasicMatch.getSeasonId());
        if (season == null) {
            throw new ServiceException("所选赛季不存在，请重新选择！");
        }
        DortmundDataScope.requireAccessible(season.getUserId(), "所选赛季不存在或没有访问权限，请重新选择！");
        Fx67llDortmundBasicTeam homeTeam = fx67llDortmundBasicTeamService.selectFx67llDortmundBasicTeamByTeamId(
                fx67llDortmundBasicMatch.getHomeTeamId());
        if (homeTeam == null) {
            throw new ServiceException("所选主队不存在，请重新选择！");
        }
        DortmundDataScope.requireAccessible(homeTeam.getUserId(), "所选主队不存在或没有访问权限，请重新选择！");
        Fx67llDortmundBasicTeam awayTeam = fx67llDortmundBasicTeamService.selectFx67llDortmundBasicTeamByTeamId(
                fx67llDortmundBasicMatch.getAwayTeamId());
        if (awayTeam == null) {
            throw new ServiceException("所选客队不存在，请重新选择！");
        }
        DortmundDataScope.requireAccessible(awayTeam.getUserId(), "所选客队不存在或没有访问权限，请重新选择！");
    }

    /**
     * 校验比赛自身的文本、枚举和时间字段，不访问关联表
     * <p>
     * 当场新建赛季或球队前先执行本方法，避免父级字段不合法时仍先写入关联数据。
     *
     * @param fx67llDortmundBasicMatch 比赛记录
     */
    private void checkMatchScalarFields(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        fx67llDortmundBasicMatch.setMatchCode(DortmundFieldValidator.requireText(
                fx67llDortmundBasicMatch.getMatchCode(), "比赛编码", DortmundModuleConfig.Field.MATCH_CODE));
        fx67llDortmundBasicMatch.setMatchVenue(DortmundFieldValidator.optionalText(
                fx67llDortmundBasicMatch.getMatchVenue(), "比赛场地", DortmundModuleConfig.Field.MATCH_VENUE));
        fx67llDortmundBasicMatch.setMatchStatus(DortmundFieldValidator.validateEnum(
                fx67llDortmundBasicMatch.getMatchStatus(), "比赛状态", true, "0", "1"));
        // 比赛结果只保留常规胜平负；让球等倍率命中结果写入独立的 odds_result 字段。
        fx67llDortmundBasicMatch.setMatchResult(DortmundFieldValidator.validateEnum(
                fx67llDortmundBasicMatch.getMatchResult(), "比赛结果", false,
                "0", "1", "2"));
        fx67llDortmundBasicMatch.setOddsResult(normalizeOddsResult(fx67llDortmundBasicMatch.getOddsResult()));
        fx67llDortmundBasicMatch.setMatchRemark(DortmundFieldValidator.optionalText(
                fx67llDortmundBasicMatch.getMatchRemark(), "比赛备注", DortmundModuleConfig.Field.MATCH_REMARK));
        if (fx67llDortmundBasicMatch.getMatchTime() == null) {
            throw new ServiceException("比赛开球时间不能为空！");
        }
    }

    /**
     * 标准化倍率赛果。
     * <p>前端多选后以逗号串提交；服务端兼容中文逗号、大小写和重复值，并按固定类型集合校验，
     * 避免非法编码进入核验链路。没有有效令牌时按未登记处理。</p>
     *
     * @param value 原始倍率赛果文本
     * @return 标准英文逗号串或 null
     */
    private String normalizeOddsResult(String value) {
        String normalized = DortmundFieldValidator.optionalText(
                value, "倍率赛果", DortmundModuleConfig.Field.MATCH_ODDS_RESULT);
        if (normalized == null) {
            return null;
        }
        Set<String> tokens = new LinkedHashSet<>();
        for (String rawToken : normalized.split(DortmundModuleConfig.Match.ODDS_RESULT_SPLIT_REGEX)) {
            String token = rawToken.trim().toUpperCase(Locale.ROOT);
            if (token.isEmpty()) {
                continue;
            }
            if (!DortmundModuleConfig.Match.ODDS_RESULT_TYPES.contains(token)) {
                throw new ServiceException("倍率赛果取值不正确，允许值为：HW/DR/AW/HH/HD/HA！");
            }
            tokens.add(token);
        }
        if (tokens.size() > DortmundModuleConfig.Match.MAX_ODDS_RESULT_COUNT) {
            throw new ServiceException("倍率赛果最多选择 2 项，且只能包含一个基础项和一个让分项！");
        }
        long baseCount = tokens.stream()
                .filter(DortmundModuleConfig.Match.BASE_ODDS_RESULT_TYPES::contains)
                .count();
        long handicapCount = tokens.stream()
                .filter(DortmundModuleConfig.Match.HANDICAP_ODDS_RESULT_TYPES::contains)
                .count();
        if (baseCount > 1 || handicapCount > 1) {
            throw new ServiceException("倍率赛果不能同时选择两个基础项或两个让分项！");
        }
        return tokens.isEmpty() ? null
                : String.join(DortmundModuleConfig.Match.ODDS_RESULT_SEPARATOR, tokens);
    }

    /**
     * 创建比赛时保存首条有效倍率记录
     *
     * @param fx67llDortmundOdds 倍率记录
     * @param matchId 比赛记录主键
     */
    private void insertInitialOdds(Fx67llDortmundOdds fx67llDortmundOdds, Long matchId) {
        if (fx67llDortmundOdds.getNewMatch() != null) {
            throw new ServiceException("新倍率记录不能继续嵌套新增比赛！");
        }
        checkInitialOddsFields(fx67llDortmundOdds);
        fx67llDortmundOdds.setMatchId(matchId);
        fx67llDortmundOdds.setOddsCode(fx67llDortmundOdds.getOddsCode().trim());
        fx67llDortmundOdds.setActiveFlag("Y");
        fx67llDortmundOdds.setUserId(SecurityUtils.getUserId());
        fx67llDortmundOdds.setCreateBy(SecurityUtils.getUsername());
        fx67llDortmundOdds.setUpdateBy(SecurityUtils.getUsername());
        fx67llDortmundOdds.setCreateTime(DateUtils.getNowDate());
        fx67llDortmundOdds.setUpdateTime(DateUtils.getNowDate());
        fx67llDortmundOdds.setDelFlag("0");
        try {
            fx67llDortmundOddsMapper.insertFx67llDortmundOdds(fx67llDortmundOdds);
        } catch (DuplicateKeyException e) {
            throw new ServiceException("倍率记录编码已存在！");
        }
    }

    /**
     * 创建比赛时同步写入关联的比赛临时信息点
     *
     * @param fx67llDortmundBasicMatch 比赛记录对象
     */
    private void insertNewInfoPoints(Fx67llDortmundBasicMatch fx67llDortmundBasicMatch) {
        List<Fx67llDortmundInfoPoint> newInfoPoints = fx67llDortmundBasicMatch.getNewInfoPoints();
        if (newInfoPoints == null || newInfoPoints.isEmpty()) {
            return;
        }
        for (Fx67llDortmundInfoPoint infoPoint : newInfoPoints) {
            infoPoint.setInfoPointType("M");
            infoPoint.setMatchId(fx67llDortmundBasicMatch.getMatchId());
            infoPoint.setTeamIds(new Long[0]);
            fx67llDortmundInfoPointService.insertFx67llDortmundInfoPoint(infoPoint);
        }
    }

    private void checkInitialOddsFields(Fx67llDortmundOdds fx67llDortmundOdds) {
        fx67llDortmundOdds.setOddsCode(DortmundFieldValidator.requireText(
                fx67llDortmundOdds.getOddsCode(), "倍率记录编码", DortmundModuleConfig.Field.ODDS_CODE));
        if (fx67llDortmundOdds.getSourceTime() == null) {
            throw new ServiceException("倍率来源时间不能为空！");
        }
        DortmundFieldValidator.validateDecimal(fx67llDortmundOdds.getHandicapValue(), "让分值",
                true, true, null, null, DortmundModuleConfig.Numeric.MAX_HANDICAP_VALUE,
                DortmundModuleConfig.Numeric.HANDICAP_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.HANDICAP_FRACTION_DIGITS);
        checkOddsValue(fx67llDortmundOdds.getHomeWinOdds(), "主胜倍率");
        checkOddsValue(fx67llDortmundOdds.getDrawOdds(), "平局倍率");
        checkOddsValue(fx67llDortmundOdds.getAwayWinOdds(), "客胜倍率");
        checkOddsValue(fx67llDortmundOdds.getHandicapHomeWinOdds(), "让分主胜倍率");
        checkOddsValue(fx67llDortmundOdds.getHandicapDrawOdds(), "让分平局倍率");
        checkOddsValue(fx67llDortmundOdds.getHandicapAwayWinOdds(), "让分客胜倍率");
        checkWeight(fx67llDortmundOdds.getHomeWinWeight(), "主胜权重");
        checkWeight(fx67llDortmundOdds.getDrawWeight(), "平局权重");
        checkWeight(fx67llDortmundOdds.getAwayWinWeight(), "客胜权重");
        checkWeight(fx67llDortmundOdds.getHandicapHomeWinWeight(), "让分主胜权重");
        checkWeight(fx67llDortmundOdds.getHandicapDrawWeight(), "让分平局权重");
        checkWeight(fx67llDortmundOdds.getHandicapAwayWinWeight(), "让分客胜权重");
        fx67llDortmundOdds.setOddsRemark(DortmundFieldValidator.optionalText(
                fx67llDortmundOdds.getOddsRemark(), "倍率记录说明",
                DortmundModuleConfig.Field.ODDS_REMARK));
    }

    private void checkOddsValue(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new ServiceException(label + "必须大于0！");
        }
        DortmundFieldValidator.validateDecimal(value, label, true, false, null, BigDecimal.ZERO,
                DortmundModuleConfig.Numeric.MAX_ODDS_VALUE,
                DortmundModuleConfig.Numeric.ODDS_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.ODDS_FRACTION_DIGITS);
    }

    private void checkWeight(BigDecimal value, String label) {
        if (value != null) {
            DortmundWeightCodec.toUnits(value, label);
        }
    }

    /**
     * 将批量主键去空、去重并按升序整理，固定加锁顺序以降低并发删除互相等待的风险。
     *
     * @param matchIds 原始比赛主键集合
     * @return 已排序去重的比赛主键
     */
    private List<Long> normalizeMatchIdsForDelete(Long[] matchIds) {
        if (matchIds == null || matchIds.length == 0) {
            return Collections.emptyList();
        }
        Set<Long> uniqueIds = new TreeSet<>();
        for (Long matchId : matchIds) {
            if (matchId == null) {
                throw new ServiceException("比赛主键不能为空！");
            }
            uniqueIds.add(matchId);
        }
        return new ArrayList<>(uniqueIds);
    }

    /**
     * 锁定比赛下全部倍率并检查业务硬引用。
     * <p>倍率本身不是删除障碍：比赛删除允许清理当前有效倍率；只有回报组合、回报证据、信息点
     * 或方案计划等会破坏历史可追溯性的引用才拒绝删除。返回值中的阻塞说明会直接反馈给前端。</p>
     *
     * @param match 已锁定且通过数据范围校验的比赛
     * @return 单场比赛的删除准备结果
     */
    private MatchDeletePreparation prepareMatchDeletion(Fx67llDortmundBasicMatch match) {
        Long matchId = match.getMatchId();
        List<Long> oddsIds = fx67llDortmundOddsMapper.selectOddsIdsByMatchIdForUpdate(matchId);
        if (oddsIds == null) {
            oddsIds = Collections.emptyList();
        }
        int combinationCount = fx67llDortmundReturnCombinationItemMapper
                .countCombinationReferencesByMatchId(matchId);
        int evidenceCount = fx67llDortmundReturnEvidenceMapper.countByMatchId(matchId);
        int infoPointCount = fx67llDortmundInfoPointMapper.countByMatchId(matchId);
        int planCount = fx67llDortmundPlanMatchRelMapper.countPlansByMatchId(matchId);
        List<String> references = new ArrayList<>();
        if (combinationCount > 0) {
            references.add("关联回报组合 " + combinationCount + " 条");
        }
        if (evidenceCount > 0) {
            references.add("关联回报证据 " + evidenceCount + " 条");
        }
        if (infoPointCount > 0) {
            references.add("关联信息点 " + infoPointCount + " 条");
        }
        if (planCount > 0) {
            references.add("关联方案 " + planCount + " 个");
        }
        String blockedMessage = null;
        if (!references.isEmpty()) {
            String matchLabel = trim(match.getMatchCode()) == null
                    ? String.valueOf(matchId) : match.getMatchCode();
            blockedMessage = "「" + matchLabel + "」" + String.join("、", references);
        }
        return new MatchDeletePreparation(matchId, oddsIds, blockedMessage);
    }

    /**
     * 单场比赛删除前的锁与依赖快照。
     */
    private static class MatchDeletePreparation {
        private final Long matchId;
        private final List<Long> oddsIds;
        private final String blockedMessage;

        private MatchDeletePreparation(Long matchId, List<Long> oddsIds, String blockedMessage) {
            this.matchId = matchId;
            this.oddsIds = oddsIds;
            this.blockedMessage = blockedMessage;
        }
    }

    /**
     * 单侧球队的导入解析结果：要么精确命中，要么携带唯一相似候选与未匹配原因。
     */
    private static class TeamResolution {
        private final Fx67llDortmundBasicTeam team;
        private final Fx67llDortmundMatchImportValidationResult.TeamMatch candidate;
        private final String error;

        private TeamResolution(Fx67llDortmundBasicTeam team,
                Fx67llDortmundMatchImportValidationResult.TeamMatch candidate, String error) {
            this.team = team;
            this.candidate = candidate;
            this.error = error;
        }
    }

    /**
     * 比赛记录导入准备结果；正式写入与只读校验共享同一份逐行结论。
     */
    private static class MatchImportPreparation {
        private final Fx67llDortmundBasicSeason season;
        private final List<PreparedMatchImport> prepared;
        private final List<List<String>> rowErrors;
        private final List<String> errors;
        private final List<Fx67llDortmundMatchImportValidationResult.TeamMatch> homeTeamCandidates;
        private final List<Fx67llDortmundMatchImportValidationResult.TeamMatch> awayTeamCandidates;
        private final List<Boolean> homeTeamMatched;
        private final List<Boolean> awayTeamMatched;

        private MatchImportPreparation(Fx67llDortmundBasicSeason season, List<PreparedMatchImport> prepared,
                List<List<String>> rowErrors, List<String> errors,
                List<Fx67llDortmundMatchImportValidationResult.TeamMatch> homeTeamCandidates,
                List<Fx67llDortmundMatchImportValidationResult.TeamMatch> awayTeamCandidates,
                List<Boolean> homeTeamMatched, List<Boolean> awayTeamMatched) {
            this.season = season;
            this.prepared = prepared;
            this.rowErrors = rowErrors;
            this.errors = errors;
            this.homeTeamCandidates = homeTeamCandidates;
            this.awayTeamCandidates = awayTeamCandidates;
            this.homeTeamMatched = homeTeamMatched;
            this.awayTeamMatched = awayTeamMatched;
        }
    }

    /**
     * 比赛结果导入准备结果；正式写入与只读校验共享同一份逐行结论。
     */
    private static class MatchResultImportPreparation {
        private final List<PreparedResultImport> prepared;
        private final List<List<String>> rowErrors;
        private final List<String> errors;

        private MatchResultImportPreparation(List<PreparedResultImport> prepared,
                List<List<String>> rowErrors, List<String> errors) {
            this.prepared = prepared;
            this.rowErrors = rowErrors;
            this.errors = errors;
        }
    }

    /**
     * 比赛记录导入的预校验结果，保留条目序号用于关联倍率写入错误。
     */
    private static class PreparedMatchImport {
        private final Fx67llDortmundBasicMatch match;
        private final List<Fx67llDortmundMatchMultiplierImport> multipliers;
        private final int rowNumber;

        private PreparedMatchImport(Fx67llDortmundBasicMatch match,
                List<Fx67llDortmundMatchMultiplierImport> multipliers, int rowNumber) {
            this.match = match;
            this.multipliers = multipliers;
            this.rowNumber = rowNumber;
        }
    }

    /**
     * 比赛结果导入的预校验结果；null 赛果表示保持原值。
     */
    private static class PreparedResultImport {
        private final Fx67llDortmundBasicMatch match;
        private final int rowNumber;
        private final boolean matchResultProvided;
        private final String matchResult;
        private final boolean multiplierResultProvided;
        private final String multiplierResult;
        private final List<Fx67llDortmundMatchMultiplierImport> multipliers;
        private final boolean resultChanged;

        private PreparedResultImport(Fx67llDortmundBasicMatch match, int rowNumber,
                boolean matchResultProvided, String matchResult, boolean multiplierResultProvided,
                String multiplierResult, List<Fx67llDortmundMatchMultiplierImport> multipliers,
                boolean resultChanged) {
            this.match = match;
            this.rowNumber = rowNumber;
            this.matchResultProvided = matchResultProvided;
            this.matchResult = matchResult;
            this.multiplierResultProvided = multiplierResultProvided;
            this.multiplierResult = multiplierResult;
            this.multipliers = multipliers;
            this.resultChanged = resultChanged;
        }
    }
}
