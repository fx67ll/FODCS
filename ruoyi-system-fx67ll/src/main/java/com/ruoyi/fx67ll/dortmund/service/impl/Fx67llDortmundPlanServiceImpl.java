package com.ruoyi.fx67ll.dortmund.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.fx67ll.dortmund.config.DortmundModuleConfig;
import com.ruoyi.fx67ll.dortmund.config.DortmundRuntimeProperties;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicMatch;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundExtraPlanRel;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundOdds;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlan;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlanReturnRel;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlanSummary;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnCombination;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnCombinationItem;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnGeneration;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnImage;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlanMatchRel;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundRoundPlanRel;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundExtraPlanRelMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundBasicMatchMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundPlanMatchRelMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundRoundPlanRelMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundOddsMapper;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundBasicMatchService;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundPlanMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundPlanReturnRelMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnCombinationMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnCombinationItemMapper;
import com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnGenerationMapper;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundReturnCombinationService;
import com.ruoyi.fx67ll.dortmund.support.DortmundFieldValidator;

/**
 * 方案计划Service业务层处理
 * <p>
 * 第1.5阶段方案以“已采用回报组合”为材料来源。预计与实际六项由前端按关联组合自动汇总，
 * 用户手工编辑后保留方案级确认值；服务端只做取值范围校验和持久化，不重新计算或覆盖。
 * “重新计算”由前端重新生成六项后再随保存请求提交。组合关系替换、摘要刷新和删除均在同一事务内完成。
 *
 * @author fx67ll
 * @date 2026-10-29
 */
@Service
public class Fx67llDortmundPlanServiceImpl implements IFx67llDortmundPlanService {
    private static final String MANUAL_GENERATION_MODE = "M";
    /** 方案手动补充组合的隐藏批次结果来源，A-自动AI、M-人工AI、L-轻量手动补充。 */
    private static final String LIGHT_RESULT_SOURCE = DortmundModuleConfig.Contract.RESULT_SOURCE_LIGHT;
    private static final String MANUAL_SELECTION_REASON = "手动补充模式选择";
    private static final String MANUAL_GENERATION_REMARK = "手动补充模式生成";
    private static final int MANUAL_ITEM_MIN_COUNT = DortmundModuleConfig.Return.MIN_COMBINATION_MATCHES;
    private static final int MANUAL_ITEM_MAX_COUNT = DortmundModuleConfig.Return.MAX_COMBINATION_MATCHES;
    private static final int MANUAL_IMAGE_MAX_COUNT = DortmundModuleConfig.Content.MAX_RETURN_IMAGES;
    private static final int MANUAL_TITLE_MAX_LENGTH = DortmundModuleConfig.Evidence.MAX_COMBINATION_TITLE_LENGTH;
    private static final int MANUAL_ODDS_FRACTION_DIGITS = DortmundModuleConfig.Numeric.RETURN_COMBINED_ODDS_FRACTION_DIGITS;
    private static final int MANUAL_AMOUNT_FRACTION_DIGITS = DortmundModuleConfig.Numeric.RETURN_AMOUNT_FRACTION_DIGITS;
    private static final int MANUAL_IMAGE_ORIGINAL_NAME_LENGTH = DortmundModuleConfig.Content.MAX_IMAGE_ORIGINAL_NAME_LENGTH;
    private static final int MANUAL_IMAGE_CONTENT_TYPE_LENGTH = DortmundModuleConfig.Content.MAX_IMAGE_CONTENT_TYPE_LENGTH;
    private static final long MILLIS_PER_HOUR = 60L * 60L * 1000L;
    private static final BigDecimal MANUAL_MAX_COMBINATION_ODDS = DortmundModuleConfig.Content.MAX_COMBINATION_ODDS;
    private static final BigDecimal MANUAL_MAX_GENERATION_AMOUNT = new BigDecimal("999999999999.99");
    private static final String IMAGE_TEMP_STATE = "T";
    private static final String IMAGE_BOUND_STATE = "B";

    /**
     * 正文最大长度
     */
    private static final int CONTENT_MAX_LENGTH = DortmundModuleConfig.Field.PLAN_CONTENT;

    /**
     * 说明最大长度
     */
    private static final int REMARK_MAX_LENGTH = DortmundModuleConfig.Field.PLAN_REMARK;

    /**
     * 方案预计倍率、实际倍率及自动派生倍率的统一上限。
     */
    private static final BigDecimal MAX_PLAN_RATE = DortmundModuleConfig.Content.MAX_PLAN_RATE;

    /**
     * 方案预计回报、实际回报及自动派生回报的统一上限。
     */
    private static final BigDecimal MAX_PLAN_AMOUNT = DortmundModuleConfig.Content.MAX_PLAN_AMOUNT;

    @Autowired
    private Fx67llDortmundPlanMapper fx67llDortmundPlanMapper;

    @Autowired
    private Fx67llDortmundPlanReturnRelMapper fx67llDortmundPlanReturnRelMapper;

    @Autowired
    private Fx67llDortmundReturnGenerationMapper fx67llDortmundReturnGenerationMapper;

    @Autowired
    private Fx67llDortmundReturnCombinationMapper fx67llDortmundReturnCombinationMapper;

    @Autowired
    private Fx67llDortmundReturnCombinationItemMapper fx67llDortmundReturnCombinationItemMapper;

    @Autowired
    private com.ruoyi.fx67ll.dortmund.mapper.Fx67llDortmundReturnImageMapper fx67llDortmundReturnImageMapper;

    @Autowired
    private Fx67llDortmundOddsMapper fx67llDortmundOddsMapper;

    @Autowired
    private IFx67llDortmundReturnCombinationService fx67llDortmundReturnCombinationService;

    @Autowired
    private Fx67llDortmundPlanMatchRelMapper fx67llDortmundPlanMatchRelMapper;

    @Autowired
    private Fx67llDortmundExtraPlanRelMapper fx67llDortmundExtraPlanRelMapper;

    @Autowired
    private Fx67llDortmundRoundPlanRelMapper fx67llDortmundRoundPlanRelMapper;

    @Autowired
    private IFx67llDortmundBasicMatchService fx67llDortmundBasicMatchService;

    @Autowired
    private Fx67llDortmundBasicMatchMapper fx67llDortmundBasicMatchMapper;

    @Autowired
    private DortmundRuntimeProperties dortmundRuntimeProperties;

    /**
     * 查询方案计划
     * <p>
     * 仅返回存在、未删除且在当前用户数据范围内的方案计划，其余情况抛出受控业务异常
     *
     * @param planId 方案计划主键
     * @return 方案计划
     */
    @Override
    public Fx67llDortmundPlan selectFx67llDortmundPlanByPlanId(Long planId) {
        Fx67llDortmundPlan plan = fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanId(planId);
        if (plan == null || !"0".equals(plan.getDelFlag()) || !checkPlanDataScope(plan.getUserId())) {
            throw new ServiceException("方案计划不存在或没有访问权限！");
        }
        fillMatchesAndCount(plan);
        fillPhase15Fields(plan);
        plan.setOddsStatistics(fx67llDortmundPlanMapper.selectOddsStatisticsByPlanId(planId));
        return plan;
    }

    /**
     * 查询方案计划列表
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 方案计划集合
     */
    @Override
    public List<Fx67llDortmundPlan> selectFx67llDortmundPlanList(Fx67llDortmundPlan fx67llDortmundPlan) {
        if (fx67llDortmundPlan == null) {
            fx67llDortmundPlan = new Fx67llDortmundPlan();
        }
        if (!hasAllDataScope()) {
            fx67llDortmundPlan.setUserId(SecurityUtils.getUserId());
        }
        fx67llDortmundPlan.setDelFlag("0");
        List<Fx67llDortmundPlan> list = fx67llDortmundPlanMapper.selectFx67llDortmundPlanList(fx67llDortmundPlan);
        fillPlanListDetails(list);
        return list;
    }

    /**
     * 新增方案计划
     * <p>
     * 文字、比赛关系、本次新建比赛、允许保存的对象键同一事务写入，任一步失败全部回滚
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan) {
        if (fx67llDortmundPlan.getCombinationIds() != null) {
            return insertPhase15Plan(fx67llDortmundPlan);
        }
        checkPlanFields(fx67llDortmundPlan);
        List<Fx67llDortmundBasicMatch> resolvedMatches = resolveMatches(fx67llDortmundPlan, null);
        fx67llDortmundPlan.setUserId(SecurityUtils.getUserId());
        fx67llDortmundPlan.setCreateBy(SecurityUtils.getUsername());
        fx67llDortmundPlan.setCreateTime(DateUtils.getNowDate());
        fx67llDortmundPlan.setDelFlag("0");
        int rows = fx67llDortmundPlanMapper.insertFx67llDortmundPlan(fx67llDortmundPlan);
        if (rows > 0) {
            insertMatchRels(fx67llDortmundPlan.getPlanId(), resolvedMatches);
        }
        return rows;
    }

    /**
     * 修改方案计划
     * <p>
     * 已关联、后来被关闭的比赛保持原关联不动，仅拒绝新选关闭比赛；保存后至少仍有一场比赛
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan) {
        if (fx67llDortmundPlan.getCombinationIds() != null) {
            return updatePhase15Plan(fx67llDortmundPlan);
        }
        if (fx67llDortmundPlan.getPlanId() == null) {
            throw new ServiceException("方案计划主键不能为空！");
        }
        Fx67llDortmundPlan oldPlan = fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanId(fx67llDortmundPlan.getPlanId());
        if (oldPlan == null || !"0".equals(oldPlan.getDelFlag())) {
            throw new ServiceException("方案计划不存在或已删除！");
        }
        if (!checkPlanDataScope(oldPlan.getUserId())) {
            throw new ServiceException("没有权限修改该方案计划！");
        }
        checkPlanFields(fx67llDortmundPlan);
        List<Long> keptMatchIds = selectPlanMatchIds(fx67llDortmundPlan.getPlanId());
        List<Fx67llDortmundBasicMatch> resolvedMatches = resolveMatches(fx67llDortmundPlan, keptMatchIds);
        if (resolvedMatches.isEmpty()) {
            throw new ServiceException("方案计划保存后至少要关联一场比赛！");
        }
        fx67llDortmundPlan.setUpdateBy(SecurityUtils.getUsername());
        fx67llDortmundPlan.setUpdateTime(DateUtils.getNowDate());
        int rows = fx67llDortmundPlanMapper.updateFx67llDortmundPlan(fx67llDortmundPlan);
        if (rows > 0) {
            fx67llDortmundPlanMatchRelMapper.deleteFx67llDortmundPlanMatchRelByPlanId(fx67llDortmundPlan.getPlanId());
            insertMatchRels(fx67llDortmundPlan.getPlanId(), resolvedMatches);
        }
        return rows;
    }

    /**
     * 批量删除方案计划
     *
     * @param planIds 需要删除的方案计划主键集合
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteFx67llDortmundPlanByPlanIds(Long[] planIds) {
        if (planIds == null || planIds.length == 0) {
            return 0;
        }
        int rows = 0;
        for (Long planId : planIds) {
            rows += deleteFx67llDortmundPlanByPlanId(planId);
        }
        return rows;
    }

    /**
     * 删除方案计划信息
     * <p>
     * 逻辑删除方案计划，同一事务删除它的比赛关系行并清理只属于它的图片文件
     *
     * @param planId 方案计划主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteFx67llDortmundPlanByPlanId(Long planId) {
        Fx67llDortmundPlan oldPlan = fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanId(planId);
        if (oldPlan == null || !"0".equals(oldPlan.getDelFlag())) {
            throw new ServiceException("方案计划不存在或已删除！");
        }
        if (!checkPlanDataScope(oldPlan.getUserId())) {
            throw new ServiceException("没有权限删除该方案计划！");
        }
        // 先确认没有被外快盈亏或数值轮次引用，避免删除后留下孤儿关系。
        checkPlanDeleteReference(planId);
        Fx67llDortmundPlan plan = new Fx67llDortmundPlan();
        plan.setPlanId(planId);
        plan.setDelFlag("2");
        plan.setUpdateBy(SecurityUtils.getUsername());
        plan.setUpdateTime(DateUtils.getNowDate());
        int rows = fx67llDortmundPlanMapper.updateFx67llDortmundPlan(plan);
        if (rows > 0) {
            List<Fx67llDortmundReturnCombination> manualCombinations = loadPlanManualCombinations(planId);
            fx67llDortmundPlanMatchRelMapper.deleteFx67llDortmundPlanMatchRelByPlanId(planId);
            fx67llDortmundPlanReturnRelMapper.deleteByPlanId(planId);
            for (Fx67llDortmundReturnCombination manualCombination : manualCombinations) {
                deleteManualCombinationCascade(manualCombination);
            }
        }
        return rows;
    }

    /**
     * 查询方案计划已保存摘要
     *
     * @param planId 方案计划主键
     * @return 方案计划摘要
     */
    @Override
    public Fx67llDortmundPlanSummary selectPlanSummary(Long planId) {
        return toPlanSummary(loadPlanForPhase15(planId));
    }

    /**
     * 刷新并保存方案计划摘要
     *
     * @param planId 方案计划主键
     * @return 方案计划摘要
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Fx67llDortmundPlanSummary refreshPlanSummary(Long planId) {
        Fx67llDortmundPlan plan = loadPlanForPhase15(planId, true);
        String content = formatPlanSummary(plan, loadPlanCombinations(planId));
        plan.setSummaryContent(content);
        // 摘要刷新成功后才置N；材料字段变化会由更新流程重新置Y。
        plan.setSummaryUpdateFlag("N");
        plan.setSummaryUpdateTime(DateUtils.getNowDate());
        plan.setUpdateBy(SecurityUtils.getUsername());
        plan.setUpdateTime(DateUtils.getNowDate());
        fx67llDortmundPlanMapper.updateFx67llDortmundPlanSummary(plan);
        return toPlanSummary(plan);
    }

    /**
     * 校验方案计划基础字段
     *
     * @param fx67llDortmundPlan 方案计划
     */
    private void checkPlanFields(Fx67llDortmundPlan fx67llDortmundPlan) {
        fx67llDortmundPlan.setPlanContent(DortmundFieldValidator.requireText(
                fx67llDortmundPlan.getPlanContent(), "方案计划正文", CONTENT_MAX_LENGTH));
        fx67llDortmundPlan.setPlanRemark(DortmundFieldValidator.optionalText(
                fx67llDortmundPlan.getPlanRemark(), "方案计划说明", REMARK_MAX_LENGTH));
        // 六项均为前端确认后的最终值：预计字段选填，实际字段必填；服务端只校验范围，不重新汇总。
        validatePlanAmount(fx67llDortmundPlan.getPlanExpectedPrincipal(), "方案预计本金");
        validatePlanRate(fx67llDortmundPlan.getPlanExpectedOdds(), "方案预计倍率");
        validatePlanAmount(fx67llDortmundPlan.getPlanExpectedReturn(), "方案预计回报");
        validateRequiredPlanAmount(fx67llDortmundPlan.getPlanActualPrincipal(), "方案实际本金");
        validateRequiredNonNegativeRate(fx67llDortmundPlan.getPlanActualOdds(), "方案实际倍率");
        validateRequiredPlanAmount(fx67llDortmundPlan.getPlanActualReturn(), "方案实际回报");
    }

    /**
     * 新增第1.5阶段方案：六项汇总值由前端确认后提交，服务端只校验并持久化，
     * 比赛关系由关联组合及方案内手动补充组合的明细派生。
     */
    private int insertPhase15Plan(Fx67llDortmundPlan plan) {
        checkPlanFields(plan);
        Date now = DateUtils.getNowDate();
        Long userId = SecurityUtils.getUserId();
        List<ManualPrepared> manualPrepared = prepareManualCombinations(plan.getManualCombinations(), userId, now);
        plan.setUserId(SecurityUtils.getUserId());
        plan.setCreateBy(SecurityUtils.getUsername());
        plan.setCreateTime(now);
        plan.setDelFlag("0");
        // 新方案还没有摘要正文，标记为Y等待用户刷新。
        plan.setSummaryUpdateFlag("Y");
        int rows = fx67llDortmundPlanMapper.insertFx67llDortmundPlan(plan);
        if (rows > 0) {
            List<Fx67llDortmundReturnCombination> manualCombinations = syncManualCombinations(
                    plan.getPlanId(), manualPrepared, Collections.emptyList(), userId, now);
            List<Long> allCombinationIds = mergeCombinationIds(plan.getCombinationIds(), manualCombinations);
            LinkedHashSet<Long> matchIds = collectRelationMatchIds(allCombinationIds, plan.getPlanId());
            plan.setUpdateBy(SecurityUtils.getUsername());
            plan.setUpdateTime(now);
            fx67llDortmundPlanMapper.updateFx67llDortmundPlanPhase15(plan);
            replacePhase15Relations(plan.getPlanId(), allCombinationIds, matchIds);
            plan.setManualCombinations(loadPlanManualCombinations(plan.getPlanId()));
        }
        return rows;
    }

    /**
     * 修改第1.5阶段方案：先锁定计划行；组合集合变化时只重建关系并强制摘要重新生成。
     * 六项方案值以请求中的最终值为准，服务端不主动清空或覆盖；前端通过手工编辑锁决定是否用自动汇总更新。
     */
    private int updatePhase15Plan(Fx67llDortmundPlan plan) {
        if (plan.getPlanId() == null) {
            throw new ServiceException("方案计划主键不能为空！");
        }
        Fx67llDortmundPlan oldPlan = fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanIdForUpdate(plan.getPlanId());
        if (oldPlan == null || !"0".equals(oldPlan.getDelFlag()) || !checkPlanDataScope(oldPlan.getUserId())) {
            throw new ServiceException("方案计划不存在或没有访问权限！");
        }
        checkPlanFields(plan);
        Date now = DateUtils.getNowDate();
        Long userId = SecurityUtils.getUserId();
        List<Long> oldCombinationIds = selectRegularCombinationIds(plan.getPlanId());
        List<Fx67llDortmundReturnCombination> oldManualCombinations = loadPlanManualCombinations(plan.getPlanId());
        String oldManualSignature = buildManualSignature(oldManualCombinations);
        List<ManualPrepared> manualPrepared = prepareManualCombinations(plan.getManualCombinations(), userId, now);
        // 先移除旧关系，随后在同一事务中差量更新手动补充组合；任何失败都会整体回滚。
        fx67llDortmundPlanReturnRelMapper.deleteByPlanId(plan.getPlanId());
        List<Fx67llDortmundReturnCombination> manualCombinations = syncManualCombinations(
                plan.getPlanId(), manualPrepared, oldManualCombinations, userId, now);
        List<Long> allCombinationIds = mergeCombinationIds(plan.getCombinationIds(), manualCombinations);
        LinkedHashSet<Long> matchIds = collectRelationMatchIds(allCombinationIds, plan.getPlanId());
        boolean manualChanged = !Objects.equals(oldManualSignature, buildManualSignature(manualCombinations));
        // 六项允许用户手工修正。前端在任一输入后锁定自动汇总，并把用户确认值原样提交；
        // 因此组合关系或轻量组合变化时不清空、不覆盖请求中的六项最终值，只刷新摘要标记。
        // 只有摘要正文仍与材料字段一致时才允许保留N，否则强制Y。
        plan.setSummaryUpdateFlag(resolveSummaryFlag(plan, oldPlan, oldCombinationIds, manualChanged));
        plan.setUpdateBy(SecurityUtils.getUsername());
        plan.setUpdateTime(now);
        int rows = fx67llDortmundPlanMapper.updateFx67llDortmundPlanPhase15(plan);
        if (rows > 0) {
            replacePhase15Relations(plan.getPlanId(), allCombinationIds, matchIds);
            plan.setCombinationIds(selectRegularCombinationIds(plan.getPlanId()));
            plan.setManualCombinations(loadPlanManualCombinations(plan.getPlanId()));
        }
        return rows;
    }

    /**
     * 校验方案关联组合并收集比赛关系。
     * <p>
     * 组合按主键升序加行锁，避免并发关联时死锁；只允许当前用户可见、已采用且未被其他计划引用的组合。
     * 预计与实际六项由前端汇总并提交，本方法不再计算金额或倍率，只验证关系并派生比赛集合。
     *
     * @param combinationIds 方案提交的 S/A 与 M 组合主键
     * @param planId         当前方案主键
     * @return 关联组合明细中的比赛主键集合
     */
    private LinkedHashSet<Long> collectRelationMatchIds(List<Long> combinationIds, Long planId) {
        LinkedHashSet<Long> matchIds = new LinkedHashSet<>();
        if (combinationIds == null || combinationIds.isEmpty()) {
            return matchIds;
        }
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(combinationIds);
        if (uniqueIds.size() != combinationIds.size()) {
            throw new ServiceException("方案计划不能关联重复的回报组合！");
        }
        List<Long> lockIds = new ArrayList<>(uniqueIds);
        if (lockIds.contains(null)) {
            throw new ServiceException("回报组合主键不能为空！");
        }
        Collections.sort(lockIds);
        for (Long combinationId : lockIds) {
            if (fx67llDortmundReturnCombinationMapper
                    .selectFx67llDortmundReturnCombinationByCombinationIdForUpdate(combinationId) == null) {
                throw new ServiceException("回报组合不存在！");
            }
            Fx67llDortmundReturnCombination combination = fx67llDortmundReturnCombinationMapper
                    .selectManualCombinationByCombinationId(combinationId);
            if (combination == null) {
                combination = fx67llDortmundReturnCombinationMapper
                        .selectFx67llDortmundReturnCombinationByCombinationId(combinationId);
            }
            if (combination == null || !"Y".equals(combination.getAdoptedFlag())) {
                throw new ServiceException("只能关联当前用户可访问且已采用的回报组合！");
            }
            if (!checkPlanDataScope(combination.getUserId())) {
                throw new ServiceException("回报组合不在当前用户数据范围内！");
            }
            Long relationPlanId = fx67llDortmundPlanReturnRelMapper.selectPlanIdByCombinationId(combinationId);
            if (relationPlanId != null && !relationPlanId.equals(planId)) {
                throw new ServiceException("回报组合已被其他方案计划引用！");
            }
            List<Fx67llDortmundReturnCombinationItem> items = fx67llDortmundReturnCombinationItemMapper
                    .selectItemsByCombinationId(combinationId);
            for (Fx67llDortmundReturnCombinationItem item : items) {
                if (item.getMatchId() != null) {
                    matchIds.add(item.getMatchId());
                }
            }
        }
        return matchIds;
    }
    /**
     * 按提交顺序重建计划-组合和计划-比赛关系；比赛关系取组合明细并集，调用方负责保证事务。
     */
    private void replacePhase15Relations(Long planId, List<Long> combinationIds, LinkedHashSet<Long> matchIds) {
        fx67llDortmundPlanReturnRelMapper.deleteByPlanId(planId);
        fx67llDortmundPlanMatchRelMapper.deleteFx67llDortmundPlanMatchRelByPlanId(planId);
        // 展示排序将0视为未配置；方案内组合关系从1开始，保持用户选择顺序。
        int sort = 1;
        try {
            if (combinationIds != null) {
                for (Long combinationId : combinationIds) {
                    Fx67llDortmundPlanReturnRel relation = new Fx67llDortmundPlanReturnRel();
                    relation.setPlanId(planId);
                    relation.setCombinationId(combinationId);
                    relation.setRelSort(sort++);
                    relation.setCreateBy(SecurityUtils.getUsername());
                    relation.setCreateTime(DateUtils.getNowDate());
                    fx67llDortmundPlanReturnRelMapper.insertFx67llDortmundPlanReturnRel(relation);
                }
            }
        } catch (DuplicateKeyException e) {
            throw new ServiceException("回报组合已被其他方案计划引用，请刷新后重试！");
        }
        for (Long matchId : matchIds) {
            Fx67llDortmundPlanMatchRel relation = new Fx67llDortmundPlanMatchRel();
            relation.setPlanId(planId);
            relation.setMatchId(matchId);
            relation.setCreateBy(SecurityUtils.getUsername());
            relation.setCreateTime(DateUtils.getNowDate());
            fx67llDortmundPlanMatchRelMapper.insertFx67llDortmundPlanMatchRel(relation);
        }
    }

    /**
     * 校验并构造方案手动补充组合。
     * <p>图片以 T 状态随整条组合提交，保存时在同一事务内校验归属并绑定；比赛明细变化不影响组合凭证。</p>
     */
    private List<ManualPrepared> prepareManualCombinations(List<Fx67llDortmundReturnCombination> source,
            Long userId, Date now) {
        List<ManualPrepared> prepared = new ArrayList<>();
        if (source == null || source.isEmpty()) {
            return prepared;
        }
        LinkedHashSet<Long> requestedIds = new LinkedHashSet<>();
        for (Fx67llDortmundReturnCombination input : source) {
            if (input == null) {
                throw new ServiceException("手动补充回报组合不能为空！");
            }
            if (input.getCombinationId() != null && !requestedIds.add(input.getCombinationId())) {
                throw new ServiceException("同一次方案保存不能重复提交手动补充回报组合！");
            }
            String title = trim(input.getCombinationTitle());
            if (title == null) {
                throw new ServiceException("手动补充回报组合标题不能为空！");
            }
            if (title.length() > MANUAL_TITLE_MAX_LENGTH) {
                throw new ServiceException("手动补充回报组合标题不能超过" + MANUAL_TITLE_MAX_LENGTH + "个字符！");
            }
            List<Fx67llDortmundReturnCombinationItem> requestedItems = input.getMatches();
            if (requestedItems == null || requestedItems.size() < MANUAL_ITEM_MIN_COUNT
                    || requestedItems.size() > MANUAL_ITEM_MAX_COUNT) {
                throw new ServiceException("手动补充回报组合必须选择" + MANUAL_ITEM_MIN_COUNT + "至"
                        + MANUAL_ITEM_MAX_COUNT + "场比赛倍率！");
            }

            BigDecimal combinedOdds = BigDecimal.ONE;
            LinkedHashSet<Long> matchIds = new LinkedHashSet<>();
            List<Fx67llDortmundReturnCombinationItem> items = new ArrayList<>();
            int itemSort = 1;
            for (Fx67llDortmundReturnCombinationItem requestedItem : requestedItems) {
                if (requestedItem == null || requestedItem.getMatchId() == null || requestedItem.getOddsId() == null) {
                    throw new ServiceException("手动补充回报组合的比赛和倍率记录不能为空！");
                }
                if (!matchIds.add(requestedItem.getMatchId())) {
                    throw new ServiceException("同一手动补充回报组合内不能重复选择同一场比赛！");
                }
                String selectionType = normalizeManualSelectionType(requestedItem.getSelectionType());
                Fx67llDortmundOdds odds = fx67llDortmundOddsMapper
                        .selectFx67llDortmundOddsByOddsId(requestedItem.getOddsId());
                if (odds == null || !"Y".equals(odds.getActiveFlag()) || "2".equals(odds.getDelFlag())
                        || !requestedItem.getMatchId().equals(odds.getMatchId())) {
                    throw new ServiceException("所选倍率记录不存在、已失效或不属于该场比赛！");
                }
                if (!checkPlanDataScope(odds.getUserId())) {
                    throw new ServiceException("所选倍率记录不在当前用户数据范围内！");
                }
                if (fx67llDortmundBasicMatchService
                        .selectFx67llDortmundBasicMatchByMatchId(requestedItem.getMatchId()) == null) {
                    throw new ServiceException("所选比赛不存在或已删除！");
                }
                BigDecimal oddsValue = resolveManualSelectionOdds(odds, selectionType);
                if (oddsValue == null || oddsValue.signum() <= 0) {
                    throw new ServiceException("所选倍率类型的数值未填写，不能加入手动补充回报组合！");
                }
                Fx67llDortmundReturnCombinationItem item = new Fx67llDortmundReturnCombinationItem();
                item.setItemId(requestedItem.getItemId());
                item.setMatchId(odds.getMatchId());
                item.setOddsId(odds.getOddsId());
                item.setSelectionType(selectionType);
                item.setOddsValueSnapshot(oddsValue);
                item.setManualWeightSnapshot(null);
                item.setAppliedWeight(BigDecimal.ONE);
                item.setSelectionReason(MANUAL_SELECTION_REASON);
                item.setItemSort(itemSort++);
                item.setCreateBy(SecurityUtils.getUsername());
                item.setCreateTime(now);
                items.add(item);
                combinedOdds = combinedOdds.multiply(oddsValue);
            }
            combinedOdds = combinedOdds.setScale(MANUAL_ODDS_FRACTION_DIGITS, RoundingMode.HALF_UP);
            if (combinedOdds.signum() <= 0 || combinedOdds.compareTo(MANUAL_MAX_COMBINATION_ODDS) > 0) {
                throw new ServiceException("手动补充回报组合倍率超出可保存范围！");
            }
            if (input.getCombinedOdds() != null
                    && input.getCombinedOdds().subtract(combinedOdds).abs().compareTo(new BigDecimal("0.000001")) > 0) {
                throw new ServiceException("手动补充回报组合倍率必须与所选倍率记录乘积一致！");
            }

            BigDecimal estimatedReturn = input.getEstimatedReturn();
            BigDecimal deviationAmount = input.getDeviationAmount();
            BigDecimal inputAmount;
            if (estimatedReturn != null && deviationAmount != null) {
                inputAmount = estimatedReturn.subtract(deviationAmount)
                        .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
                BigDecimal recalculated = inputAmount.multiply(combinedOdds)
                        .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
                if (recalculated.subtract(estimatedReturn).abs().compareTo(new BigDecimal("0.01")) > 0) {
                    throw new ServiceException("手动补充回报组合的预计回报与倍率、本金关系不一致！");
                }
            } else if (estimatedReturn != null) {
                inputAmount = estimatedReturn.divide(combinedOdds, MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            } else if (deviationAmount != null) {
                if (combinedOdds.compareTo(BigDecimal.ONE) == 0) {
                    throw new ServiceException("组合倍率为1时无法仅凭偏差金额推算本金，请补充预计回报！");
                }
                inputAmount = deviationAmount.divide(combinedOdds.subtract(BigDecimal.ONE),
                        MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            } else {
                throw new ServiceException("手动补充回报组合至少需要填写预计回报或偏差金额！");
            }
            if (inputAmount.signum() <= 0 || inputAmount.compareTo(MANUAL_MAX_GENERATION_AMOUNT) > 0) {
                throw new ServiceException("手动补充回报组合推算的本金必须大于0且不能超出批次金额范围！");
            }
            estimatedReturn = inputAmount.multiply(combinedOdds)
                    .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            deviationAmount = estimatedReturn.subtract(inputAmount)
                    .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);

            Fx67llDortmundReturnCombination combination = new Fx67llDortmundReturnCombination();
            combination.setCombinationId(input.getCombinationId());
            combination.setCombinationTitle(title);
            combination.setCombinedOdds(combinedOdds);
            combination.setEstimatedReturn(estimatedReturn);
            combination.setDeviationAmount(deviationAmount);
            combination.setActualPrincipal(input.getActualPrincipal());
            combination.setActualOdds(input.getActualOdds());
            combination.setActualReturn(input.getActualReturn());
            combination.setAdoptedFlag("Y");
            combination.setGenerationMode(MANUAL_GENERATION_MODE);
            combination.setResultSource(LIGHT_RESULT_SOURCE);
            combination.setReviewBy(SecurityUtils.getUsername());
            combination.setReviewTime(now);
            combination.setUserId(userId);
            combination.setCreateBy(SecurityUtils.getUsername());
            combination.setCreateTime(now);
            combination.setUpdateBy(SecurityUtils.getUsername());
            combination.setUpdateTime(now);
            combination.setMatches(items);
            combination.setImages(input.getImages() == null
                    ? new ArrayList<>() : new ArrayList<>(input.getImages()));
            normalizeManualActualMetrics(combination);

            ManualPrepared value = new ManualPrepared();
            value.combination = combination;
            value.inputAmount = inputAmount;
            prepared.add(value);
        }
        return prepared;
    }

    private String normalizeManualSelectionType(String value) {
        String type = value == null ? "" : value.trim().toUpperCase();
        for (String allowed : DortmundModuleConfig.Contract.SELECTION_TYPES) {
            if (allowed.equals(type)) {
                return type;
            }
        }
        throw new ServiceException("手动补充回报组合的选择类型不正确！");
    }

    private BigDecimal resolveManualSelectionOdds(Fx67llDortmundOdds odds, String selectionType) {
        switch (selectionType) {
            case "HW":
                return odds.getHomeWinOdds();
            case "DR":
                return odds.getDrawOdds();
            case "AW":
                return odds.getAwayWinOdds();
            case "HH":
                return odds.getHandicapHomeWinOdds();
            case "HD":
                return odds.getHandicapDrawOdds();
            case "HA":
                return odds.getHandicapAwayWinOdds();
            default:
                throw new ServiceException("手动补充回报组合的选择类型不正确！");
        }
    }

    private void normalizeManualActualMetrics(Fx67llDortmundReturnCombination combination) {
        BigDecimal principal = combination.getActualPrincipal();
        BigDecimal odds = combination.getActualOdds();
        BigDecimal actualReturn = combination.getActualReturn();
        int count = (principal == null ? 0 : 1) + (odds == null ? 0 : 1) + (actualReturn == null ? 0 : 1);
        if (count >= 2) {
            if (principal == null) {
                if (odds.signum() <= 0) {
                    throw new ServiceException("实际倍率必须大于0！");
                }
                principal = actualReturn.divide(odds, MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            } else if (odds == null) {
                if (principal.signum() <= 0) {
                    throw new ServiceException("实际本金必须大于0！");
                }
                odds = actualReturn.divide(principal, MANUAL_ODDS_FRACTION_DIGITS, RoundingMode.HALF_UP);
            } else if (actualReturn == null) {
                actualReturn = principal.multiply(odds)
                        .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            }
            BigDecimal recalculated = principal.multiply(odds)
                    .setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP);
            if (recalculated.subtract(actualReturn).abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new ServiceException("实际本金、实际倍率与实际回报之间的关系不一致！");
            }
        }
        if (principal != null && principal.signum() <= 0) {
            throw new ServiceException("实际本金必须大于0！");
        }
        if (odds != null && odds.signum() <= 0) {
            throw new ServiceException("实际倍率必须大于0！");
        }
        if (actualReturn != null && actualReturn.signum() < 0) {
            throw new ServiceException("实际回报不能小于0！");
        }
        combination.setActualPrincipal(principal == null ? null
                : principal.setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP));
        combination.setActualOdds(odds == null ? null
                : odds.setScale(MANUAL_ODDS_FRACTION_DIGITS, RoundingMode.HALF_UP));
        combination.setActualReturn(actualReturn == null ? null
                : actualReturn.setScale(MANUAL_AMOUNT_FRACTION_DIGITS, RoundingMode.HALF_UP));
    }

    /**
     * 差量保存方案内手动补充组合；缺失的旧组合、旧明细按方案编辑规则清理。
     */
    private List<Fx67llDortmundReturnCombination> syncManualCombinations(Long planId,
            List<ManualPrepared> prepared, List<Fx67llDortmundReturnCombination> existing, Long userId, Date now) {
        Map<Long, Fx67llDortmundReturnCombination> existingById = new LinkedHashMap<>();
        for (Fx67llDortmundReturnCombination combination : existing) {
            if (combination.getCombinationId() != null) {
                existingById.put(combination.getCombinationId(), combination);
            }
        }
        List<Fx67llDortmundReturnCombination> saved = new ArrayList<>();
        LinkedHashSet<Long> retainedIds = new LinkedHashSet<>();
        for (ManualPrepared value : prepared) {
            Fx67llDortmundReturnCombination combination = value.combination;
            if (combination.getCombinationId() != null) {
                Fx67llDortmundReturnCombination old = existingById.get(combination.getCombinationId());
                if (old == null) {
                    throw new ServiceException("手动补充回报组合不属于当前方案或已删除，请刷新后重试！");
                }
                combination.setGenerationId(old.getGenerationId());
                combination.setGenerationCode(old.getGenerationCode());
                String snapshot = buildManualRequestSnapshot(planId, combination, value.inputAmount);
                if (fx67llDortmundReturnGenerationMapper.updateManualGenerationFinancials(
                        old.getGenerationId(), value.inputAmount, value.inputAmount, snapshot, now,
                        SecurityUtils.getUsername()) != 1) {
                    throw new ServiceException("手动补充回报组合隐藏批次更新失败，请刷新后重试！");
                }
                if (fx67llDortmundReturnCombinationMapper.updateManualCombination(combination) != 1) {
                    throw new ServiceException("手动补充回报组合已被删除或状态变化，请刷新后重试！");
                }
                syncManualCombinationItems(combination, now);
            } else {
                createManualCombination(planId, combination, value.inputAmount, userId, now);
            }
            bindManualCombinationTempImages(combination, userId);
            retainedIds.add(combination.getCombinationId());
            saved.add(loadManualCombinationDetails(combination));
        }
        for (Fx67llDortmundReturnCombination old : existing) {
            if (old.getCombinationId() != null && !retainedIds.contains(old.getCombinationId())) {
                deleteManualCombinationCascade(old);
            }
        }
        return saved;
    }

    private void createManualCombination(Long planId, Fx67llDortmundReturnCombination combination,
            BigDecimal inputAmount, Long userId, Date now) {
        Fx67llDortmundReturnGeneration generation = new Fx67llDortmundReturnGeneration();
        generation.setGenerationCode(createManualCode("G"));
        generation.setGenerationMode(MANUAL_GENERATION_MODE);
        generation.setInputAmount(inputAmount);
        generation.setTargetAmount(inputAmount);
        generation.setRequestSnapshot(buildManualRequestSnapshot(planId, combination, inputAmount));
        generation.setGenerationStatus("1");
        generation.setGenerationRemark(MANUAL_GENERATION_REMARK);
        generation.setGeneratedCount(1);
        generation.setStartedTime(now);
        generation.setFinishedTime(now);
        generation.setUserId(userId);
        generation.setClientRequestId("L" + UUID.randomUUID().toString().replace("-", ""));
        generation.setAttemptCount(0);
        generation.setMaxAttempts(0);
        generation.setResultSource(LIGHT_RESULT_SOURCE);
        generation.setDataAsOf(now);
        generation.setAiSceneCode("DORTMUND_RETURN_COMBINATION");
        generation.setAiContractVersion("1.0");
        generation.setAiEvidenceStatus("N");
        generation.setCreateBy(SecurityUtils.getUsername());
        generation.setCreateTime(now);
        generation.setUpdateBy(SecurityUtils.getUsername());
        generation.setUpdateTime(now);
        if (fx67llDortmundReturnGenerationMapper.insertFx67llDortmundReturnGeneration(generation) != 1) {
            throw new ServiceException("手动补充回报组合隐藏批次创建失败！");
        }
        combination.setGenerationId(generation.getGenerationId());
        combination.setGenerationCode(generation.getGenerationCode());
        combination.setCombinationCode(createManualCode("C"));
        if (fx67llDortmundReturnCombinationMapper.insertManualCombination(combination) != 1) {
            throw new ServiceException("手动补充回报组合创建失败！");
        }
        syncManualCombinationItems(combination, now);
    }

    private void syncManualCombinationItems(Fx67llDortmundReturnCombination combination, Date now) {
        List<Fx67llDortmundReturnCombinationItem> existingItems = fx67llDortmundReturnCombinationItemMapper
                .selectItemsByCombinationId(combination.getCombinationId());
        Map<Long, Fx67llDortmundReturnCombinationItem> existingByMatch = new LinkedHashMap<>();
        Map<Long, Fx67llDortmundReturnCombinationItem> existingById = new LinkedHashMap<>();
        for (Fx67llDortmundReturnCombinationItem item : existingItems) {
            existingByMatch.put(item.getMatchId(), item);
            existingById.put(item.getItemId(), item);
        }
        LinkedHashSet<Long> retainedIds = new LinkedHashSet<>();
        for (Fx67llDortmundReturnCombinationItem item : combination.getMatches()) {
            Fx67llDortmundReturnCombinationItem old = existingByMatch.get(item.getMatchId());
            if (item.getItemId() != null && (existingById.get(item.getItemId()) == null
                    || old == null || !item.getItemId().equals(old.getItemId()))) {
                throw new ServiceException("手动补充回报组合明细不属于当前组合，请刷新后重试！");
            }
            item.setCombinationId(combination.getCombinationId());
            if (old == null) {
                item.setCreateBy(SecurityUtils.getUsername());
                item.setCreateTime(now);
                fx67llDortmundReturnCombinationItemMapper.insertFx67llDortmundReturnCombinationItem(item);
            } else {
                item.setItemId(old.getItemId());
                if (fx67llDortmundReturnCombinationItemMapper.updateManualCombinationItem(item) != 1) {
                    throw new ServiceException("手动补充回报组合明细更新失败，请刷新后重试！");
                }
            }
            retainedIds.add(item.getItemId());
        }
        for (Fx67llDortmundReturnCombinationItem old : existingItems) {
            if (!retainedIds.contains(old.getItemId())) {
                fx67llDortmundReturnCombinationItemMapper.deleteItemById(old.getItemId());
            }
        }
    }

    /**
     * 将方案保存请求携带的临时图片绑定到当前轻量组合。
     * <p>只接受当前用户、未绑定、未过期的 T 图片；整条组合最多保留三张有效图片。</p>
     */
    private void bindManualCombinationTempImages(Fx67llDortmundReturnCombination combination, Long userId) {
        List<Fx67llDortmundReturnImage> images = combination.getImages();
        if (images == null || images.isEmpty()) {
            return;
        }
        LinkedHashSet<Long> imageIds = new LinkedHashSet<>();
        for (Fx67llDortmundReturnImage image : images) {
            if (image == null || image.getImageId() == null || !imageIds.add(image.getImageId())) {
                throw new ServiceException("方案手动补充组合图片参数不正确，请重新上传！");
            }
        }
        int activeCount = fx67llDortmundReturnImageMapper
                .countActiveImagesByCombinationId(combination.getCombinationId());
        if (activeCount + imageIds.size() > MANUAL_IMAGE_MAX_COUNT) {
            throw new ServiceException("每条手动补充回报组合最多只能保留" + MANUAL_IMAGE_MAX_COUNT + "张有效图片！");
        }
        Date now = DateUtils.getNowDate();
        for (Long imageId : imageIds) {
            Fx67llDortmundReturnImage image = fx67llDortmundReturnImageMapper.selectByImageIdForUpdate(imageId);
            if (image == null || !IMAGE_TEMP_STATE.equals(image.getImageState())
                    || !Objects.equals(userId, image.getUserId())
                    || image.getCombinationId() != null) {
                throw new ServiceException("方案手动补充组合图片不存在、已绑定或不属于当前用户！");
            }
            if (image.getExpireTime() != null && !image.getExpireTime().after(now)) {
                throw new ServiceException("方案手动补充组合图片已过期，请重新上传！");
            }
        }
        for (Long imageId : imageIds) {
            if (fx67llDortmundReturnImageMapper.bindToCombination(
                    imageId, combination.getCombinationId(), userId) != 1) {
                throw new ServiceException("方案手动补充组合图片绑定失败，请刷新后重试！");
            }
        }
    }

    private void deleteManualCombinationCascade(Fx67llDortmundReturnCombination combination) {
        if (combination == null || combination.getCombinationId() == null) {
            return;
        }
        fx67llDortmundReturnImageMapper.detachAndMarkDeleteByCombinationId(
                combination.getCombinationId(), "方案手动补充组合删除");
        fx67llDortmundReturnCombinationItemMapper.deleteItemsByCombinationId(combination.getCombinationId());
        fx67llDortmundReturnCombinationMapper.deleteManualCombination(combination.getCombinationId());
        if (combination.getGenerationId() != null) {
            fx67llDortmundReturnGenerationMapper.deleteManualGenerationById(combination.getGenerationId());
        }
    }

    private Fx67llDortmundReturnCombination loadManualCombinationDetails(Fx67llDortmundReturnCombination combination) {
        if (combination == null || combination.getCombinationId() == null) {
            return combination;
        }
        List<Fx67llDortmundReturnCombinationItem> items = fx67llDortmundReturnCombinationItemMapper
                .selectItemsByCombinationId(combination.getCombinationId());
        List<Fx67llDortmundReturnImage> images = fx67llDortmundReturnImageMapper
                .selectActiveImagesByCombinationId(combination.getCombinationId());
        combination.setMatches(items);
        combination.setImages(images);
        combination.setMatchCount(items.size());
        combination.setImageCount(images.size());
        return combination;
    }

    private List<Fx67llDortmundReturnCombination> loadPlanManualCombinations(Long planId) {
        List<Fx67llDortmundReturnCombination> combinations = fx67llDortmundReturnCombinationMapper
                .selectManualCombinationsByPlanId(planId);
        if (combinations == null) {
            return new ArrayList<>();
        }
        for (Fx67llDortmundReturnCombination combination : combinations) {
            loadManualCombinationDetails(combination);
        }
        return combinations;
    }

    /**
     * 上传方案手动补充组合的临时凭证图片。
     * <p>先登记 T 状态且不绑定方案/明细，方案保存时再统一绑定到当前轻量组合；未绑定的临时记录由现有清理任务回收。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Fx67llDortmundReturnImage uploadManualCombinationTempImage(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传图片不能为空！");
        }
        if (file.getSize() > DortmundModuleConfig.Content.MAX_RETURN_IMAGE_BYTES) {
            throw new ServiceException("上传图片大小不能超过"
                    + (DortmundModuleConfig.Content.MAX_RETURN_IMAGE_BYTES / 1024 / 1024) + "MB！");
        }
        String objectKey = FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
        Date now = DateUtils.getNowDate();
        String username = SecurityUtils.getUsername();
        Fx67llDortmundReturnImage image = new Fx67llDortmundReturnImage();
        image.setCombinationId(null);
        image.setObjectKey(objectKey);
        image.setOriginalName(limitText(file.getOriginalFilename(), MANUAL_IMAGE_ORIGINAL_NAME_LENGTH));
        image.setContentType(limitText(file.getContentType(), MANUAL_IMAGE_CONTENT_TYPE_LENGTH));
        image.setFileSize(file.getSize());
        image.setUserId(SecurityUtils.getUserId());
        image.setImageState(IMAGE_TEMP_STATE);
        image.setExpireTime(new Date(now.getTime()
                + Math.max(dortmundRuntimeProperties.getReturn().getImage().getTempHours(), 1) * MILLIS_PER_HOUR));
        image.setDeleteAttempts(0);
        image.setCreateBy(username);
        image.setCreateTime(now);
        image.setUpdateBy(username);
        image.setUpdateTime(now);
        try {
            if (fx67llDortmundReturnImageMapper.insertImage(image) != 1) {
                throw new ServiceException("方案手动补充组合临时图片登记失败，请重新上传！");
            }
        } catch (Exception e) {
            deleteUploadedImageQuietly(objectKey);
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("方案手动补充组合临时图片上传失败，请重新上传！");
        }
        return image;
    }

    /**
     * 删除当前用户尚未绑定的方案手动补充组合临时图片。
     * <p>只允许删除 T 状态且组合、明细均为空的登记，删除动作复用现有 D 状态清理流程。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeManualCombinationTempImage(Long imageId) {
        if (imageId == null) {
            throw new ServiceException("图片主键不能为空！");
        }
        Long userId = SecurityUtils.getUserId();
        Fx67llDortmundReturnImage image = fx67llDortmundReturnImageMapper.selectByImageIdForUpdate(imageId);
        if (image == null || !IMAGE_TEMP_STATE.equals(image.getImageState())
                || image.getCombinationId() != null
                || !Objects.equals(userId, image.getUserId())) {
            throw new ServiceException("临时图片不存在、已绑定或不属于当前用户！");
        }
        if (fx67llDortmundReturnImageMapper.markDeletePending(imageId, "用户删除方案手动补充组合临时图片") != 1) {
            throw new ServiceException("临时图片状态已变化，请刷新后重试！");
        }
        return 1;
    }

    /**
     * 上传方案内手动补充组合图片。
     * <p>先锁定并校验方案、组合归属，再复用通用图片存储能力；图片归属整条组合，数据库失败时仅补偿本次文件。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Fx67llDortmundReturnImage uploadManualCombinationImage(Long planId, Long combinationId,
            MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传图片不能为空！");
        }
        if (file.getSize() > DortmundModuleConfig.Content.MAX_RETURN_IMAGE_BYTES) {
            throw new ServiceException("上传图片大小不能超过"
                    + (DortmundModuleConfig.Content.MAX_RETURN_IMAGE_BYTES / 1024 / 1024) + "MB！");
        }
        Fx67llDortmundReturnCombination combination = requireManualPlanCombination(planId, combinationId, true);
        if (fx67llDortmundReturnImageMapper.countActiveImagesByCombinationId(combinationId)
                >= MANUAL_IMAGE_MAX_COUNT) {
            throw new ServiceException("每条手动补充回报组合最多只能保留" + MANUAL_IMAGE_MAX_COUNT + "张有效图片！");
        }

        String objectKey = FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
        Date now = DateUtils.getNowDate();
        String username = SecurityUtils.getUsername();
        Fx67llDortmundReturnImage image = new Fx67llDortmundReturnImage();
        image.setCombinationId(null);
        image.setObjectKey(objectKey);
        image.setOriginalName(limitText(file.getOriginalFilename(), MANUAL_IMAGE_ORIGINAL_NAME_LENGTH));
        image.setContentType(limitText(file.getContentType(), MANUAL_IMAGE_CONTENT_TYPE_LENGTH));
        image.setFileSize(file.getSize());
        image.setUserId(combination.getUserId());
        image.setImageState(IMAGE_TEMP_STATE);
        image.setExpireTime(new Date(now.getTime()
                + Math.max(dortmundRuntimeProperties.getReturn().getImage().getTempHours(), 1) * MILLIS_PER_HOUR));
        image.setDeleteAttempts(0);
        image.setCreateBy(username);
        image.setCreateTime(now);
        image.setUpdateBy(username);
        image.setUpdateTime(now);
        try {
            if (fx67llDortmundReturnImageMapper.insertImage(image) != 1) {
                throw new ServiceException("方案手动补充组合图片登记失败，请重新上传！");
            }
            if (fx67llDortmundReturnImageMapper.bindToCombination(
                    image.getImageId(), combinationId, combination.getUserId()) != 1) {
                throw new ServiceException("方案手动补充组合图片绑定失败，请刷新后重试！");
            }
            if (fx67llDortmundPlanMapper.markSummaryUpdateByPlanId(planId, username) != 1) {
                throw new ServiceException("方案摘要状态更新失败，请刷新后重试！");
            }
        } catch (Exception e) {
            deleteUploadedImageQuietly(objectKey);
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("方案手动补充组合图片上传失败，请重新上传！");
        }
        image.setCombinationId(combinationId);
        image.setImageState(IMAGE_BOUND_STATE);
        image.setExpireTime(null);
        return image;
    }

    /**
     * 删除方案内手动补充组合图片。登记先转为待删除，由现有图片清理任务回收对象文件。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeManualCombinationImage(Long planId, Long combinationId, Long imageId) {
        if (imageId == null) {
            throw new ServiceException("图片主键不能为空！");
        }
        Fx67llDortmundReturnCombination combination = requireManualPlanCombination(planId, combinationId, true);
        Fx67llDortmundReturnImage image = fx67llDortmundReturnImageMapper.selectByImageIdForUpdate(imageId);
        if (image == null || !combinationId.equals(image.getCombinationId())
                || !IMAGE_BOUND_STATE.equals(image.getImageState())
                || !combination.getUserId().equals(image.getUserId())) {
            throw new ServiceException("方案手动补充组合图片不存在、已删除或不属于当前组合！");
        }
        if (fx67llDortmundReturnImageMapper.markDeletePending(imageId, "用户删除方案手动补充组合图片") != 1) {
            throw new ServiceException("方案手动补充组合图片状态已变化，请刷新后重试！");
        }
        if (fx67llDortmundPlanMapper.markSummaryUpdateByPlanId(planId, SecurityUtils.getUsername()) != 1) {
            throw new ServiceException("方案摘要状态更新失败，请刷新后重试！");
        }
        return 1;
    }

    private Fx67llDortmundReturnCombination requireManualPlanCombination(Long planId, Long combinationId,
            boolean forUpdate) {
        if (planId == null || combinationId == null) {
            throw new ServiceException("方案和手动补充回报组合主键不能为空！");
        }
        Fx67llDortmundPlan plan = forUpdate
                ? fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanIdForUpdate(planId)
                : fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanId(planId);
        if (plan == null || !"0".equals(plan.getDelFlag()) || !checkPlanDataScope(plan.getUserId())) {
            throw new ServiceException("方案计划不存在或没有访问权限！");
        }
        Fx67llDortmundReturnCombination combination = forUpdate
                ? fx67llDortmundReturnCombinationMapper
                        .selectFx67llDortmundReturnCombinationByCombinationIdForUpdate(combinationId)
                : fx67llDortmundReturnCombinationMapper
                        .selectFx67llDortmundReturnCombinationByCombinationId(combinationId);
        if (combination == null || !MANUAL_GENERATION_MODE.equals(combination.getGenerationMode())
                || !Objects.equals(plan.getUserId(), combination.getUserId())) {
            throw new ServiceException("手动补充回报组合不存在或不属于当前方案！");
        }
        List<Long> manualIds = fx67llDortmundReturnCombinationMapper
                .selectManualCombinationIdsByPlanId(planId);
        if (manualIds == null || !manualIds.contains(combinationId)) {
            throw new ServiceException("手动补充回报组合不属于当前方案！");
        }
        return combination;
    }

    private void deleteUploadedImageQuietly(String objectKey) {
        if (objectKey == null || !objectKey.startsWith(Constants.RESOURCE_PREFIX + "/")) {
            return;
        }
        try {
            String filePath = RuoYiConfig.getProfile() + objectKey.substring(Constants.RESOURCE_PREFIX.length());
            FileUtils.deleteFile(filePath);
        } catch (Exception ignored) {
            // 对象文件清理失败不影响业务异常返回，孤儿扫描仍可兜底。
        }
    }

    private String limitText(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }

    private List<Long> mergeCombinationIds(List<Long> regularIds,
            List<Fx67llDortmundReturnCombination> manualCombinations) {
        List<Long> result = new ArrayList<>();
        LinkedHashSet<Long> seen = new LinkedHashSet<>();
        if (regularIds != null) {
            for (Long id : regularIds) {
                if (id != null && seen.add(id)) {
                    result.add(id);
                }
            }
        }
        for (Fx67llDortmundReturnCombination combination : manualCombinations) {
            if (combination.getCombinationId() != null && seen.add(combination.getCombinationId())) {
                result.add(combination.getCombinationId());
            }
        }
        return result;
    }

    private List<Long> selectRegularCombinationIds(Long planId) {
        List<Long> allIds = selectPlanCombinationIds(planId);
        List<Fx67llDortmundReturnCombination> manual = loadPlanManualCombinations(planId);
        LinkedHashSet<Long> manualIds = new LinkedHashSet<>();
        for (Fx67llDortmundReturnCombination combination : manual) {
            manualIds.add(combination.getCombinationId());
        }
        allIds.removeAll(manualIds);
        return allIds;
    }

    private String buildManualSignature(List<Fx67llDortmundReturnCombination> combinations) {
        if (combinations == null || combinations.isEmpty()) {
            return "";
        }
        List<Fx67llDortmundReturnCombination> sorted = new ArrayList<>(combinations);
        sorted.sort((left, right) -> String.valueOf(left.getCombinationId())
                .compareTo(String.valueOf(right.getCombinationId())));
        StringBuilder builder = new StringBuilder();
        for (Fx67llDortmundReturnCombination combination : sorted) {
            builder.append(combination.getCombinationId()).append('|')
                    .append(combination.getCombinationTitle()).append('|')
                    .append(combination.getCombinedOdds()).append('|')
                    .append(combination.getEstimatedReturn()).append('|')
                    .append(combination.getDeviationAmount()).append('|')
                    .append(combination.getActualPrincipal()).append('|')
                    .append(combination.getActualOdds()).append('|')
                    .append(combination.getActualReturn()).append(';');
            if (combination.getMatches() != null) {
                List<Fx67llDortmundReturnCombinationItem> items = new ArrayList<>(combination.getMatches());
                items.sort((left, right) -> String.valueOf(left.getMatchId())
                        .compareTo(String.valueOf(right.getMatchId())));
                for (Fx67llDortmundReturnCombinationItem item : items) {
                    builder.append(item.getItemId()).append(':').append(item.getMatchId()).append(':')
                            .append(item.getOddsId()).append(':').append(item.getSelectionType()).append(',');
                }
            }
            if (combination.getImages() != null) {
                List<Long> imageIds = new ArrayList<>();
                for (Fx67llDortmundReturnImage image : combination.getImages()) {
                    if (image != null && image.getImageId() != null) {
                        imageIds.add(image.getImageId());
                    }
                }
                Collections.sort(imageIds);
                for (Long imageId : imageIds) {
                    builder.append(imageId).append(',');
                }
            }
            builder.append('#');
        }
        return builder.toString();
    }

    private String buildManualRequestSnapshot(Long planId, Fx67llDortmundReturnCombination combination,
            BigDecimal inputAmount) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("source", "PLAN_MANUAL_SUPPLEMENT");
        snapshot.put("planId", planId);
        snapshot.put("formulaVersion", "M1.0");
        snapshot.put("combinationTitle", combination.getCombinationTitle());
        snapshot.put("inputAmount", inputAmount);
        snapshot.put("combinedOdds", combination.getCombinedOdds());
        snapshot.put("estimatedReturn", combination.getEstimatedReturn());
        snapshot.put("deviationAmount", combination.getDeviationAmount());
        snapshot.put("actualPrincipal", combination.getActualPrincipal());
        snapshot.put("actualOdds", combination.getActualOdds());
        snapshot.put("actualReturn", combination.getActualReturn());
        snapshot.put("itemCount", combination.getMatches() == null ? 0 : combination.getMatches().size());
        return JSON.toJSONString(snapshot);
    }

    private String createManualCode(String prefix) {
        return DateUtils.dateTimeNow("yyyyMMddHHmmss") + prefix
                + UUID.randomUUID().toString().replace("-", "").substring(0, 7);
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<Long> selectPlanCombinationIds(Long planId) {
        List<Long> ids = new ArrayList<>();
        for (Fx67llDortmundPlanReturnRel relation : fx67llDortmundPlanReturnRelMapper.selectListByPlanId(planId)) {
            ids.add(relation.getCombinationId());
        }
        return ids;
    }

    private List<Fx67llDortmundReturnCombination> loadPlanCombinations(Long planId) {
        List<Fx67llDortmundReturnCombination> combinations = new ArrayList<>();
        for (Long combinationId : selectPlanCombinationIds(planId)) {
            // 方案摘要同时读取 S/A 与 M；不能走通用详情接口，后者按边界拒绝 M。
            Fx67llDortmundReturnCombination combination = fx67llDortmundReturnCombinationMapper
                    .selectFx67llDortmundReturnCombinationByCombinationId(combinationId);
            if (combination != null) {
                List<Fx67llDortmundReturnCombinationItem> items = fx67llDortmundReturnCombinationItemMapper
                        .selectItemsByCombinationId(combinationId);
                combination.setMatches(items);
                combination.setMatchCount(items.size());
                combinations.add(combination);
            }
        }
        return combinations;
    }

    private Fx67llDortmundPlan loadPlanForPhase15(Long planId) {
        return loadPlanForPhase15(planId, false);
    }

    private Fx67llDortmundPlan loadPlanForPhase15(Long planId, boolean forUpdate) {
        Fx67llDortmundPlan plan = forUpdate
                ? fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanIdForUpdate(planId)
                : fx67llDortmundPlanMapper.selectFx67llDortmundPlanByPlanId(planId);
        if (plan == null || !"0".equals(plan.getDelFlag()) || !checkPlanDataScope(plan.getUserId())) {
            throw new ServiceException("方案计划不存在或没有访问权限！");
        }
        fillPhase15Fields(plan);
        return plan;
    }

    private void fillPhase15Fields(Fx67llDortmundPlan plan) {
        // 回读真实关系，通用核验只统计 S/A；M 记录通过独立集合交还方案页维护。
        List<Long> allCombinationIds = selectPlanCombinationIds(plan.getPlanId());
        List<Fx67llDortmundReturnCombination> manualCombinations = loadPlanManualCombinations(plan.getPlanId());
        LinkedHashSet<Long> manualIds = new LinkedHashSet<>();
        for (Fx67llDortmundReturnCombination combination : manualCombinations) {
            manualIds.add(combination.getCombinationId());
        }
        List<Long> regularIds = new ArrayList<>(allCombinationIds);
        regularIds.removeAll(manualIds);
        plan.setCombinationIds(regularIds);
        plan.setManualCombinations(manualCombinations);
        fillPlanCombinationVerification(plan, regularIds, loadCombinationVerificationStatuses(regularIds));
    }

    private Fx67llDortmundPlanSummary toPlanSummary(Fx67llDortmundPlan plan) {
        Fx67llDortmundPlanSummary summary = new Fx67llDortmundPlanSummary();
        summary.setPlanId(plan.getPlanId());
        summary.setContent(plan.getSummaryContent());
        summary.setGeneratedTime(plan.getSummaryUpdateTime());
        summary.setSummaryUpdateFlag(plan.getSummaryUpdateFlag() == null ? "Y" : plan.getSummaryUpdateFlag());
        return summary;
    }

    private String formatPlanSummary(Fx67llDortmundPlan plan, List<Fx67llDortmundReturnCombination> combinations) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < combinations.size(); i++) {
            Fx67llDortmundReturnCombination combination = combinations.get(i);
            builder.append(i + 1).append(". ").append(planSummaryCombinationTitle(combination)).append('\n');
            Map<String, List<Fx67llDortmundReturnCombinationItem>> matches = new LinkedHashMap<>();
            if (combination.getMatches() != null) {
                for (Fx67llDortmundReturnCombinationItem item : combination.getMatches()) {
                    if (item == null) {
                        continue;
                    }
                    String matchKey = item.getMatchId() != null ? "id:" + item.getMatchId()
                            : "code:" + item.getMatchCode();
                    matches.computeIfAbsent(matchKey, key -> new ArrayList<>()).add(item);
                }
            }
            if (matches.isEmpty()) {
                builder.append("   - 暂无比赛明细\n");
                continue;
            }
            for (List<Fx67llDortmundReturnCombinationItem> matchItems : matches.values()) {
                Fx67llDortmundReturnCombinationItem first = matchItems.get(0);
                builder.append("   - ").append(planSummaryMatchLabel(first)).append("：");
                LinkedHashSet<String> selections = new LinkedHashSet<>();
                for (Fx67llDortmundReturnCombinationItem matchItem : matchItems) {
                    selections.add(planSummarySelectionLabel(matchItem.getSelectionType()));
                }
                builder.append(String.join("、", selections)).append('\n');
            }
        }
        if (builder.length() > 0 && builder.charAt(builder.length() - 1) == '\n') {
            builder.deleteCharAt(builder.length() - 1);
        }
        return builder.toString();
    }

    private String planSummaryCombinationTitle(Fx67llDortmundReturnCombination combination) {
        if (combination.getCombinationTitle() != null && !combination.getCombinationTitle().trim().isEmpty()) {
            return combination.getCombinationTitle().trim();
        }
        if (combination.getCombinationCode() != null && !combination.getCombinationCode().trim().isEmpty()) {
            return combination.getCombinationCode().trim();
        }
        return "未命名回报组合";
    }

    private String planSummaryMatchLabel(Fx67llDortmundReturnCombinationItem item) {
        String homeTeam = item.getHomeTeamName() == null ? "" : item.getHomeTeamName().trim();
        String awayTeam = item.getAwayTeamName() == null ? "" : item.getAwayTeamName().trim();
        if (!homeTeam.isEmpty() || !awayTeam.isEmpty()) {
            return (homeTeam.isEmpty() ? "主队待补充" : homeTeam) + " vs "
                    + (awayTeam.isEmpty() ? "客队待补充" : awayTeam);
        }
        if (item.getMatchSummary() != null && !item.getMatchSummary().trim().isEmpty()) {
            return item.getMatchSummary().trim();
        }
        return item.getMatchCode() == null || item.getMatchCode().trim().isEmpty()
                ? "比赛信息待补充" : item.getMatchCode().trim();
    }

    private String planSummarySelectionLabel(String selectionType) {
        if (selectionType == null) {
            return "选择类型待补充";
        }
        switch (selectionType.trim()) {
            case "HW":
                return "主胜";
            case "DR":
                return "平局";
            case "AW":
                return "客胜";
            case "HH":
                return "让分主胜";
            case "HD":
                return "让分平";
            case "HA":
                return "让分客胜";
            default:
                return selectionType.trim();
        }
    }

    private boolean sameIds(List<Long> left, List<Long> right) {
        return new LinkedHashSet<>(left == null ? new ArrayList<Long>() : left)
                .equals(new LinkedHashSet<>(right == null ? new ArrayList<Long>() : right));
    }

    /**
     * 解析摘要更新标记。
     * <p>
     * Y表示摘要已过期、需要刷新；N表示摘要正文仍与当前计划数据一致。新增计划和数据有变化的修改一律强制Y，
     * 只有摘要正文存在、组合关系及摘要所包含的业务字段均未变化时，才允许用户显式提交N。
     */
    private String resolveSummaryFlag(Fx67llDortmundPlan plan, Fx67llDortmundPlan oldPlan,
            List<Long> oldCombinationIds, boolean manualChanged) {
        String requested = plan.getSummaryUpdateFlag();
        if (requested == null || requested.trim().isEmpty()) {
            return "Y";
        }
        if (!"Y".equals(requested) && !"N".equals(requested)) {
            throw new ServiceException("摘要更新标记只能为Y或N！");
        }
        if ("Y".equals(requested)) {
            return "Y";
        }
        boolean materialChanged = !Objects.equals(plan.getPlanContent(), oldPlan.getPlanContent())
                || !sameAmount(plan.getPlanExpectedPrincipal(), oldPlan.getPlanExpectedPrincipal())
                || !sameAmount(plan.getPlanExpectedOdds(), oldPlan.getPlanExpectedOdds())
                || !sameAmount(plan.getPlanExpectedReturn(), oldPlan.getPlanExpectedReturn())
                || !sameAmount(plan.getPlanActualPrincipal(), oldPlan.getPlanActualPrincipal())
                || !sameAmount(plan.getPlanActualOdds(), oldPlan.getPlanActualOdds())
                || !sameAmount(plan.getPlanActualReturn(), oldPlan.getPlanActualReturn())
                || !Objects.equals(plan.getPlanRemark(), oldPlan.getPlanRemark())
                || !sameIds(oldCombinationIds, plan.getCombinationIds())
                || manualChanged;
        if (!"N".equals(oldPlan.getSummaryUpdateFlag()) || oldPlan.getSummaryUpdateTime() == null) {
            return "Y";
        }
        if (materialChanged || oldPlan.getSummaryContent() == null || oldPlan.getSummaryContent().trim().isEmpty()) {
            return "Y";
        }
        return "N";
    }

    private boolean sameAmount(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return left == right;
        }
        return left.compareTo(right) == 0;
    }


    private void validatePlanRate(BigDecimal value, String label) {
        DortmundFieldValidator.validateDecimal(value, label, false, false, null, BigDecimal.ZERO,
                MAX_PLAN_RATE,
                DortmundModuleConfig.Numeric.PLAN_RATE_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.PLAN_RATE_FRACTION_DIGITS);
    }

    private void validatePlanAmount(BigDecimal value, String label) {
        DortmundFieldValidator.validateDecimal(value, label, false, false, BigDecimal.ZERO, null,
                MAX_PLAN_AMOUNT,
                DortmundModuleConfig.Numeric.PLAN_AMOUNT_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.PLAN_AMOUNT_FRACTION_DIGITS);
    }

    /**
     * 校验必填的实际金额字段。
     */
    private void validateRequiredPlanAmount(BigDecimal value, String label) {
        DortmundFieldValidator.validateDecimal(value, label, true, false, BigDecimal.ZERO, null,
                MAX_PLAN_AMOUNT,
                DortmundModuleConfig.Numeric.PLAN_AMOUNT_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.PLAN_AMOUNT_FRACTION_DIGITS);
    }

    /**
     * 校验必填的非负实际倍率；允许为0，表示方案没有产生返还。
     */
    private void validateRequiredNonNegativeRate(BigDecimal value, String label) {
        DortmundFieldValidator.validateDecimal(value, label, true, false, BigDecimal.ZERO, null,
                MAX_PLAN_RATE,
                DortmundModuleConfig.Numeric.PLAN_RATE_INTEGER_DIGITS,
                DortmundModuleConfig.Numeric.PLAN_RATE_FRACTION_DIGITS);
    }

    /** 方案保存前构造的手动补充组合及其隐藏批次基础金额。 */
    private static class ManualPrepared {
        private Fx67llDortmundReturnCombination combination;
        private BigDecimal inputAmount;
    }

    /**
     * 解析方案计划的比赛集合：matchIds 引用已有正常比赛，newMatches 当场新建，合并去重后至少一场
     * <p>
     * 修改时已关联、后来被关闭的比赛保持原关联不动，仅拒绝新选关闭比赛
     *
     * @param fx67llDortmundPlan 方案计划
     * @param keptMatchIds       保留的已关联比赛集合（新增时为空）
     * @return 解析后的比赛集合
     */
    private List<Fx67llDortmundBasicMatch> resolveMatches(Fx67llDortmundPlan fx67llDortmundPlan, List<Long> keptMatchIds) {
        List<Fx67llDortmundBasicMatch> resolvedMatches = new ArrayList<>();
        LinkedHashSet<Long> matchIdSet = new LinkedHashSet<>();
        if (keptMatchIds != null) {
            matchIdSet.addAll(keptMatchIds);
        }
        Long[] matchIds = fx67llDortmundPlan.getMatchIds();
        if (matchIds != null) {
            for (Long matchId : matchIds) {
                Fx67llDortmundBasicMatch match = fx67llDortmundBasicMatchService.selectFx67llDortmundBasicMatchByMatchId(matchId);
                if (match == null) {
                    throw new ServiceException("所选比赛不存在，请重新选择！");
                }
                if (!"0".equals(match.getMatchStatus()) && (keptMatchIds == null || !keptMatchIds.contains(matchId))) {
                    throw new ServiceException("已关闭的比赛不能进入方案计划，请改选正常比赛！");
                }
                if (matchIdSet.add(matchId)) {
                    resolvedMatches.add(match);
                }
            }
        }
        List<Fx67llDortmundBasicMatch> newMatches = fx67llDortmundPlan.getNewMatches();
        if (newMatches != null) {
            for (Fx67llDortmundBasicMatch newMatch : newMatches) {
                checkNewMatchFields(newMatch);
                newMatch.setAnalysisCount(null);
                try {
                    fx67llDortmundBasicMatchService.insertFx67llDortmundBasicMatch(newMatch);
                } catch (ServiceException e) {
                    throw e;
                }
                if (matchIdSet.add(newMatch.getMatchId())) {
                    resolvedMatches.add(newMatch);
                }
            }
        }
        if (resolvedMatches.isEmpty()) {
            throw new ServiceException("方案计划至少要关联一场比赛！");
        }
        return resolvedMatches;
    }

    /**
     * 校验当场新建比赛的字段：只能引用已有赛季和球队，资料状态必须为正常
     *
     * @param newMatch 当场新建比赛
     */
    private void checkNewMatchFields(Fx67llDortmundBasicMatch newMatch) {
        if (newMatch.getNewSeason() != null || newMatch.getNewHomeTeam() != null || newMatch.getNewAwayTeam() != null) {
            throw new ServiceException("方案计划内新建比赛只能引用已有赛季和球队，不能当场新建！");
        }
        if (newMatch.getMatchStatus() == null || !"0".equals(newMatch.getMatchStatus())) {
            throw new ServiceException("方案计划内新建比赛的资料状态必须为正常！");
        }
    }

    /**
     * 批量插入方案计划与比赛关系行
     *
     * @param planId          方案计划主键
     * @param resolvedMatches 解析后的比赛集合
     */
    private void insertMatchRels(Long planId, List<Fx67llDortmundBasicMatch> resolvedMatches) {
        for (Fx67llDortmundBasicMatch match : resolvedMatches) {
            Fx67llDortmundPlanMatchRel rel = new Fx67llDortmundPlanMatchRel();
            rel.setPlanId(planId);
            rel.setMatchId(match.getMatchId());
            rel.setCreateBy(SecurityUtils.getUsername());
            rel.setCreateTime(DateUtils.getNowDate());
            fx67llDortmundPlanMatchRelMapper.insertFx67llDortmundPlanMatchRel(rel);
        }
    }

    /**
     * 查询方案计划当前已关联的比赛ID集合
     *
     * @param planId 方案计划主键
     * @return 比赛ID集合
     */
    private List<Long> selectPlanMatchIds(Long planId) {
        List<Long> matchIds = new ArrayList<>();
        Fx67llDortmundPlanMatchRel relQuery = new Fx67llDortmundPlanMatchRel();
        relQuery.setPlanId(planId);
        List<Fx67llDortmundPlanMatchRel> relList = fx67llDortmundPlanMatchRelMapper.selectFx67llDortmundPlanMatchRelList(relQuery);
        if (relList != null) {
            for (Fx67llDortmundPlanMatchRel rel : relList) {
                matchIds.add(rel.getMatchId());
            }
        }
        return matchIds;
    }

    /**
     * 填充方案计划的关联比赛与数量（只读展示）
     *
     * @param plan 方案计划
     */
    private void fillMatchesAndCount(Fx67llDortmundPlan plan) {
        List<Long> matchIds = selectPlanMatchIds(plan.getPlanId());
        List<Fx67llDortmundBasicMatch> matches = new ArrayList<>();
        for (Long matchId : matchIds) {
            Fx67llDortmundBasicMatch match = fx67llDortmundBasicMatchService.selectFx67llDortmundBasicMatchByMatchId(matchId);
            if (match != null) {
                matches.add(match);
            }
        }
        plan.setMatches(matches);
        plan.setMatchCount(matches.size());
    }

    /**
     * 批量补全方案计划列表的关联比赛与回报组合，避免逐行查询
     *
     * @param plans 当前页方案计划
     */
    private void fillPlanListDetails(List<Fx67llDortmundPlan> plans) {
        if (plans == null || plans.isEmpty()) {
            return;
        }
        List<Long> planIds = new ArrayList<>();
        Map<Long, List<Long>> matchIdsByPlan = new LinkedHashMap<>();
        Map<Long, List<Fx67llDortmundBasicMatch>> matchesByPlan = new LinkedHashMap<>();
        Map<Long, List<Long>> combinationIdsByPlan = new LinkedHashMap<>();
        for (Fx67llDortmundPlan plan : plans) {
            if (plan.getPlanId() == null) {
                continue;
            }
            planIds.add(plan.getPlanId());
            matchIdsByPlan.put(plan.getPlanId(), new ArrayList<>());
            matchesByPlan.put(plan.getPlanId(), new ArrayList<>());
            combinationIdsByPlan.put(plan.getPlanId(), new ArrayList<>());
        }
        if (planIds.isEmpty()) {
            return;
        }

        List<Fx67llDortmundPlanMatchRel> matchRelations =
                fx67llDortmundPlanMatchRelMapper.selectFx67llDortmundPlanMatchRelListByPlanIds(planIds);
        LinkedHashSet<Long> matchIds = new LinkedHashSet<>();
        if (matchRelations != null) {
            for (Fx67llDortmundPlanMatchRel relation : matchRelations) {
                List<Long> planMatchIds = matchIdsByPlan.get(relation.getPlanId());
                if (planMatchIds != null && relation.getMatchId() != null) {
                    planMatchIds.add(relation.getMatchId());
                    matchIds.add(relation.getMatchId());
                }
            }
        }

        Map<Long, Fx67llDortmundBasicMatch> matchById = new HashMap<>();
        if (!matchIds.isEmpty()) {
            List<Fx67llDortmundBasicMatch> matches =
                    fx67llDortmundBasicMatchMapper.selectFx67llDortmundBasicMatchListByIds(new ArrayList<>(matchIds));
            if (matches != null) {
                for (Fx67llDortmundBasicMatch match : matches) {
                    matchById.put(match.getMatchId(), match);
                }
            }
        }
        for (Map.Entry<Long, List<Long>> entry : matchIdsByPlan.entrySet()) {
            List<Fx67llDortmundBasicMatch> planMatches = matchesByPlan.get(entry.getKey());
            for (Long matchId : entry.getValue()) {
                Fx67llDortmundBasicMatch match = matchById.get(matchId);
                if (match != null) {
                    planMatches.add(match);
                }
            }
        }

        List<Fx67llDortmundPlanReturnRel> returnRelations =
                fx67llDortmundPlanReturnRelMapper.selectListByPlanIds(planIds);
        if (returnRelations != null) {
            for (Fx67llDortmundPlanReturnRel relation : returnRelations) {
                List<Long> planCombinationIds = combinationIdsByPlan.get(relation.getPlanId());
                if (planCombinationIds != null && relation.getCombinationId() != null) {
                    planCombinationIds.add(relation.getCombinationId());
                }
            }
        }

        LinkedHashSet<Long> allCombinationIds = new LinkedHashSet<>();
        for (List<Long> planCombinationIds : combinationIdsByPlan.values()) {
            allCombinationIds.addAll(planCombinationIds);
        }
        Map<Long, String> verificationStatusByCombination =
                loadCombinationVerificationStatuses(new ArrayList<>(allCombinationIds));
        LinkedHashSet<Long> manualCombinationIds = new LinkedHashSet<>();
        if (!allCombinationIds.isEmpty()) {
            List<Long> batchManualIds = fx67llDortmundReturnCombinationMapper
                    .selectManualCombinationIdsByPlanIds(new ArrayList<>(planIds));
            if (batchManualIds != null) {
                manualCombinationIds.addAll(batchManualIds);
            }
        }
        for (Fx67llDortmundPlan plan : plans) {
            if (plan.getPlanId() == null) {
                continue;
            }
            List<Fx67llDortmundBasicMatch> matches = matchesByPlan.get(plan.getPlanId());
            plan.setMatches(matches == null ? new ArrayList<>() : matches);
            plan.setMatchCount(matches == null ? 0 : matches.size());
            List<Long> combinationIds = combinationIdsByPlan.get(plan.getPlanId());
            List<Long> regularIds = combinationIds == null ? new ArrayList<>() : combinationIds;
            if (!manualCombinationIds.isEmpty()) {
                regularIds.removeAll(manualCombinationIds);
            }
            plan.setCombinationIds(regularIds);
            fillPlanCombinationVerification(plan, regularIds, verificationStatusByCombination);
        }
    }

    /**
     * 一次查询当前页或当前详情涉及的全部组合核验状态，避免逐方案查询。
     *
     * @param combinationIds 回报组合主键集合
     * @return 组合主键到核验状态的映射
     */
    private Map<Long, String> loadCombinationVerificationStatuses(List<Long> combinationIds) {
        Map<Long, String> statusMap = new HashMap<>();
        if (combinationIds == null || combinationIds.isEmpty()) {
            return statusMap;
        }
        List<Fx67llDortmundReturnCombination> statuses =
                fx67llDortmundReturnCombinationMapper.selectVerificationStatusesByIds(combinationIds);
        if (statuses != null) {
            for (Fx67llDortmundReturnCombination status : statuses) {
                if (status.getCombinationId() != null) {
                    statusMap.put(status.getCombinationId(), status.getVerificationStatus());
                }
            }
        }
        return statusMap;
    }

    /**
     * 汇总方案关联组合的核验状态：任一失败即为失败；全部成功才是成功；任一未核验或缺失保持未核验。
     * 未关联组合的方案返回 null，前端不展示核验标签。
     *
     * @param combinationIds 方案关联组合主键
     * @param statusMap      组合核验状态映射
     * @return Y、N 或 null（null 同时表示无关联组合或仍为未核验，前端结合组合关系区分展示）
     */
    private String resolvePlanVerificationStatus(List<Long> combinationIds, Map<Long, String> statusMap) {
        if (combinationIds == null || combinationIds.isEmpty()) {
            return null;
        }
        boolean allSuccess = true;
        boolean anyFailed = false;
        for (Long combinationId : combinationIds) {
            String status = statusMap == null ? null : statusMap.get(combinationId);
            if (DortmundModuleConfig.Contract.VERIFICATION_FAILED.equals(status)) {
                anyFailed = true;
            }
            if (!DortmundModuleConfig.Contract.VERIFICATION_SUCCESS.equals(status)) {
                allSuccess = false;
            }
        }
        if (anyFailed) {
            return DortmundModuleConfig.Contract.VERIFICATION_FAILED;
        }
        return allSuccess ? DortmundModuleConfig.Contract.VERIFICATION_SUCCESS
                : DortmundModuleConfig.Contract.VERIFICATION_UNVERIFIED;
    }

    /**
     * 汇总并写入方案关联组合的核验数量和总体状态。
     * 成功、失败均以组合当前核验结论为准，其余情况（含状态缺失）统一计入未核验，
     * 保证前端三项统计之和始终等于方案实际关联组合数。
     *
     * @param plan            方案计划
     * @param combinationIds  关联组合主键集合
     * @param statusMap       组合核验状态映射
     */
    private void fillPlanCombinationVerification(Fx67llDortmundPlan plan, List<Long> combinationIds,
                                                 Map<Long, String> statusMap) {
        int successCount = 0;
        int failedCount = 0;
        int unverifiedCount = 0;
        if (combinationIds != null) {
            for (Long combinationId : combinationIds) {
                String status = statusMap == null ? null : statusMap.get(combinationId);
                if (DortmundModuleConfig.Contract.VERIFICATION_SUCCESS.equals(status)) {
                    successCount++;
                } else if (DortmundModuleConfig.Contract.VERIFICATION_FAILED.equals(status)) {
                    failedCount++;
                } else {
                    unverifiedCount++;
                }
            }
        }
        plan.setCombinationSuccessCount(successCount);
        plan.setCombinationFailedCount(failedCount);
        plan.setCombinationUnverifiedCount(unverifiedCount);
        plan.setCombinationVerificationStatus(resolvePlanVerificationStatus(combinationIds, statusMap));
    }

    /**
     * 删除前校验方案计划是否被外快盈亏或数值轮次关系引用
     *
     * @param planId 方案计划主键
     */
    private void checkPlanDeleteReference(Long planId) {
        Fx67llDortmundExtraPlanRel extraRelQuery = new Fx67llDortmundExtraPlanRel();
        extraRelQuery.setPlanId(planId);
        List<Fx67llDortmundExtraPlanRel> extraRelList = fx67llDortmundExtraPlanRelMapper.selectFx67llDortmundExtraPlanRelList(extraRelQuery);
        if (extraRelList != null && !extraRelList.isEmpty()) {
            throw new ServiceException("方案计划已被外快盈亏引用，不能删除；请在外快盈亏编辑中解除关联或删除该记录");
        }
        Fx67llDortmundRoundPlanRel roundRelQuery = new Fx67llDortmundRoundPlanRel();
        roundRelQuery.setPlanId(planId);
        List<Fx67llDortmundRoundPlanRel> roundRelList = fx67llDortmundRoundPlanRelMapper.selectFx67llDortmundRoundPlanRelList(roundRelQuery);
        if (roundRelList != null && !roundRelList.isEmpty()) {
            throw new ServiceException("方案计划已被数值轮次引用，不能删除；请作废所属版本或删除对应的上一轮");
        }
    }

    /**
     * 判断当前用户是否拥有"全部数据"权限角色
     *
     * @return 是否全部数据权限
     */
    private boolean hasAllDataScope() {
        List<SysRole> roles = SecurityUtils.getLoginUser().getUser().getRoles();
        if (roles != null) {
            for (SysRole role : roles) {
                if ("1".equals(role.getDataScope())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 校验当前用户对方案计划的数据范围
     *
     * @param planUserId 方案计划归属用户ID
     * @return 是否可见
     */
    private boolean checkPlanDataScope(Long planUserId) {
        return hasAllDataScope() || SecurityUtils.getUserId().equals(planUserId);
    }

}
