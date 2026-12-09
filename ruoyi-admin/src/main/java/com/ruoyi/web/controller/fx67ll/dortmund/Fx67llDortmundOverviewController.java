package com.ruoyi.web.controller.fx67ll.dortmund;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundOverviewService;

/**
 * Dortmund 模块总览统计Controller。
 *
 * @author fx67ll
 * @date 2026-12-09
 */
@RestController
@RequestMapping("/dortmund/overview")
public class Fx67llDortmundOverviewController extends BaseController {
    @Autowired
    private IFx67llDortmundOverviewService fx67llDortmundOverviewService;

    /**
     * 查询总览统计、AI组合命中率与最近回报组合批次。
     * <p>具备回报组合、方案计划或比赛任一读取权限即可访问；服务层继续按当前用户数据范围收窄。</p>
     */
    @PreAuthorize("@ss.hasAnyPermi('dortmund:return:list,dortmund:plan:list,dortmund:match:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics() {
        return success(fx67llDortmundOverviewService.selectOverviewStatistics());
    }
}