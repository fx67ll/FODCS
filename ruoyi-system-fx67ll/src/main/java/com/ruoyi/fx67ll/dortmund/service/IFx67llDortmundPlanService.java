package com.ruoyi.fx67ll.dortmund.service;

import java.util.List;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlan;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlanSummary;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnImage;
import org.springframework.web.multipart.MultipartFile;

/**
 * 方案计划Service接口
 *
 * @author fx67ll
 * @date 2026-10-29
 */
public interface IFx67llDortmundPlanService {
    /**
     * 查询方案计划
     *
     * @param planId 方案计划主键
     * @return 方案计划
     */
    public Fx67llDortmundPlan selectFx67llDortmundPlanByPlanId(Long planId);

    /**
     * 查询方案计划列表
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 方案计划集合
     */
    public List<Fx67llDortmundPlan> selectFx67llDortmundPlanList(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 新增方案计划
     * <p>
     * 文字、比赛关系、本次新建比赛、允许保存的对象键同一事务写入
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int insertFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 修改方案计划
     * <p>
     * 保存后至少仍有一场比赛，已关联、后来被关闭的比赛保持原关联不动
     *
     * @param fx67llDortmundPlan 方案计划
     * @return 结果
     */
    public int updateFx67llDortmundPlan(Fx67llDortmundPlan fx67llDortmundPlan);

    /**
     * 批量删除方案计划
     * <p>
     * 仍被未删除的外快盈亏或数值轮次关系引用时拒绝；删除时同事务删除比赛关系行并清理只属于它的图片文件
     *
     * @param planIds 需要删除的方案计划主键集合
     * @return 结果
     */
    public int deleteFx67llDortmundPlanByPlanIds(Long[] planIds);

    /**
     * 删除方案计划信息
     *
     * @param planId 方案计划主键
     * @return 结果
     */
    public int deleteFx67llDortmundPlanByPlanId(Long planId);

    /**
     * 查询方案计划已保存摘要
     *
     * @param planId 方案计划主键
     * @return 方案计划摘要
     */
    public Fx67llDortmundPlanSummary selectPlanSummary(Long planId);

    /**
     * 刷新并保存方案计划摘要
     *
     * @param planId 方案计划主键
     * @return 方案计划摘要
     */
    public Fx67llDortmundPlanSummary refreshPlanSummary(Long planId);

    /**
     * 上传方案手动补充组合的凭证图片。
     * <p>图片归属整条轻量组合，不按比赛倍率明细拆分。</p>
     *
     * @param planId        方案计划主键
     * @param combinationId 手动补充回报组合主键
     * @param file          上传图片
     * @return 已绑定图片登记
     * @throws Exception 文件存储异常
     */
    public Fx67llDortmundReturnImage uploadManualCombinationImage(Long planId, Long combinationId,
            MultipartFile file) throws Exception;

    /**
     * 上传方案手动补充组合的临时凭证图片。
     * <p>图片先以 T 状态登记，不绑定方案或明细；保存方案时再统一绑定到当前轻量组合。</p>
     *
     * @param file 上传图片
     * @return 已登记的临时图片
     * @throws Exception 文件存储异常
     */
    public Fx67llDortmundReturnImage uploadManualCombinationTempImage(MultipartFile file) throws Exception;

    /**
     * 删除当前用户尚未绑定的方案手动补充组合临时图片。
     *
     * @param imageId 图片登记主键
     * @return 结果
     */
    public int removeManualCombinationTempImage(Long imageId);

    /**
     * 删除方案手动补充组合的凭证图片。
     *
     * @param planId        方案计划主键
     * @param combinationId 手动补充回报组合主键
     * @param imageId       图片登记主键
     * @return 结果
     */
    public int removeManualCombinationImage(Long planId, Long combinationId, Long imageId);
}
