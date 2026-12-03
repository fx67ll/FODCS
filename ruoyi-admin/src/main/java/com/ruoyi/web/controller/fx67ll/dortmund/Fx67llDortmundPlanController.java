package com.ruoyi.web.controller.fx67ll.dortmund;

import java.io.IOException;
import java.util.List;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.RepeatSubmit;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundPlan;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundPlanService;
import com.ruoyi.fx67ll.dortmund.util.DortmundExportUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 方案计划Controller
 *
 * @author fx67ll
 * @date 2026-10-29
 */
@RestController
@RequestMapping("/dortmund/plan")
public class Fx67llDortmundPlanController extends BaseController {
    /** 方案计划导出字段白名单，保留预计/实际与摘要字段。 */
    private static final String[] EXPORT_COLUMNS = {
            "planId", "planContent", "planExpectedPrincipal", "planExpectedOdds", "planExpectedReturn",
            "planActualPrincipal", "planActualReturn", "planActualOdds", "summaryContent",
            "summaryUpdateFlag", "summaryUpdateTime",
            "planRemark", "userId", "createBy", "createTime", "updateBy", "updateTime", "delFlag"
    };

    @Autowired
    private IFx67llDortmundPlanService fx67llDortmundPlanService;

    /**
     * 查询方案计划列表
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:list')")
    @GetMapping("/list")
    public TableDataInfo list(Fx67llDortmundPlan fx67llDortmundPlan) {
        startPage();
        List<Fx67llDortmundPlan> list = fx67llDortmundPlanService.selectFx67llDortmundPlanList(fx67llDortmundPlan);
        return getDataTable(list);
    }

    /**
     * APP 查询方案计划卡片列表。
     * <p>沿用服务层当前登录用户数据范围，分页参数由 APP 专用分页工具解析；
     * 与 Web 管理端菜单权限解耦，避免移动端因缺少菜单入口而无法查看自己的方案。</p>
     */
    @GetMapping("/getPlanListForApp")
    public TableDataInfo getPlanListForApp(Fx67llDortmundPlan fx67llDortmundPlan) {
        startPageForApp();
        return getDataTable(fx67llDortmundPlanService.selectFx67llDortmundPlanList(fx67llDortmundPlan));
    }

    /**
     * APP 查询方案计划详情。
     * <p>详情复用 Web 端业务组装逻辑，返回关联比赛和回报组合主键；
     * 关联组合的标题、核验状态等展示字段由移动端按主键通过 APP 回报组合接口补齐。</p>
     */
    @GetMapping("/getPlanInfoForApp/{planId}")
    public AjaxResult getPlanInfoForApp(@PathVariable("planId") Long planId) {
        return success(fx67llDortmundPlanService.selectFx67llDortmundPlanByPlanId(planId));
    }

    /**
     * 导出方案计划列表
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:export')")
    @Log(title = "方案计划", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Fx67llDortmundPlan fx67llDortmundPlan,
            @RequestParam(value = "exportType", required = false, defaultValue = "excel") String exportType)
            throws IOException {
        List<Fx67llDortmundPlan> list = fx67llDortmundPlanService.selectFx67llDortmundPlanList(fx67llDortmundPlan);
        if (DortmundExportUtils.isStructured(exportType)) {
            DortmundExportUtils.export(response, "dortmund-plan", exportType,
                    "fx67ll_dortmund_plan", EXPORT_COLUMNS, list);
            return;
        }
        ExcelUtil<Fx67llDortmundPlan> util = new ExcelUtil<Fx67llDortmundPlan>(Fx67llDortmundPlan.class);
        util.exportExcel(response, list, "方案计划数据");
    }

    /**
     * 获取方案计划详细信息
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:query')")
    @GetMapping(value = "/{planId}")
    public AjaxResult getInfo(@PathVariable("planId") Long planId) {
        return success(fx67llDortmundPlanService.selectFx67llDortmundPlanByPlanId(planId));
    }

    /**
     * 获取方案计划已保存摘要
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:summary')")
    @GetMapping("/{planId}/summary")
    public AjaxResult summary(@PathVariable("planId") Long planId) {
        return success(fx67llDortmundPlanService.selectPlanSummary(planId));
    }

    /**
     * 刷新并保存方案计划摘要
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:summary')")
    @Log(title = "方案计划摘要", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{planId}/summary/refresh")
    public AjaxResult refreshSummary(@PathVariable("planId") Long planId) {
        return success(fx67llDortmundPlanService.refreshPlanSummary(planId));
    }

    /**
     * 新增方案计划
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:add')")
    @Log(title = "方案计划", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public AjaxResult add(@RequestBody Fx67llDortmundPlan fx67llDortmundPlan) {
        return toAjax(fx67llDortmundPlanService.insertFx67llDortmundPlan(fx67llDortmundPlan));
    }

    /**
     * 修改方案计划
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:edit')")
    @Log(title = "方案计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public AjaxResult edit(@RequestBody Fx67llDortmundPlan fx67llDortmundPlan) {
        return toAjax(fx67llDortmundPlanService.updateFx67llDortmundPlan(fx67llDortmundPlan));
    }

    /**
     * 上传方案内手动补充组合明细的凭证图片
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:edit')")
    @Log(title = "手动补充回报组合图片", businessType = BusinessType.INSERT)
    @PostMapping("/{planId:\\d+}/manual-combination/{combinationId:\\d+}/item/{itemId:\\d+}/image")
    public AjaxResult uploadManualItemImage(@PathVariable("planId") Long planId,
            @PathVariable("combinationId") Long combinationId, @PathVariable("itemId") Long itemId,
            @RequestParam("file") MultipartFile file) throws Exception {
        return success(fx67llDortmundPlanService.uploadManualItemImage(planId, combinationId, itemId, file));
    }

    /**
     * 删除方案内手动补充组合明细的凭证图片
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:edit')")
    @Log(title = "手动补充回报组合图片", businessType = BusinessType.DELETE)
    @DeleteMapping("/{planId:\\d+}/manual-combination/{combinationId:\\d+}/item/{itemId:\\d+}/image/{imageId:\\d+}")
    public AjaxResult removeManualItemImage(@PathVariable("planId") Long planId,
            @PathVariable("combinationId") Long combinationId, @PathVariable("itemId") Long itemId,
            @PathVariable("imageId") Long imageId) {
        return toAjax(fx67llDortmundPlanService.removeManualItemImage(planId, combinationId, itemId, imageId));
    }

    /**
     * 删除方案计划
     */
    @PreAuthorize("@ss.hasPermi('dortmund:plan:remove')")
    @Log(title = "方案计划", businessType = BusinessType.DELETE)
    @DeleteMapping("/{planIds}")
    public AjaxResult remove(@PathVariable Long[] planIds) {
        return toAjax(fx67llDortmundPlanService.deleteFx67llDortmundPlanByPlanIds(planIds));
    }
}
