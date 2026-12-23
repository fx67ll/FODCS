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
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundBasicTeam;
import com.ruoyi.fx67ll.dortmund.service.IFx67llDortmundBasicTeamService;
import com.ruoyi.fx67ll.dortmund.util.DortmundExportUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 球队管理Controller
 *
 * @author ruoyi
 * @date 2026-03-03
 */
@RestController
@RequestMapping("/dortmund/team")
public class Fx67llDortmundBasicTeamController extends BaseController {
    /** 球队导出字段白名单，JSON 使用业务字段名，SQL 自动转换为下划线列名。 */
    private static final String[] EXPORT_COLUMNS = {
            "teamId", "teamCode", "teamName", "teamNameShort", "teamNameEn", "teamLogoUrl",
            "teamVenue", "teamCountry", "teamTag", "teamStatus", "teamSort", "teamRemark",
            "userId", "createBy", "createTime", "updateBy", "updateTime", "delFlag"
    };

    @Autowired
    private IFx67llDortmundBasicTeamService fx67llDortmundBasicTeamService;

    /**
     * 查询球队管理列表
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:list')")
    @GetMapping("/list")
    public TableDataInfo list(Fx67llDortmundBasicTeam fx67llDortmundBasicTeam) {
        startPage();
        List<Fx67llDortmundBasicTeam> list = fx67llDortmundBasicTeamService
                .selectFx67llDortmundBasicTeamListForCurrentUser(fx67llDortmundBasicTeam);
        return getDataTable(list);
    }

    /**
     * APP 查询当前登录用户可用的正常球队列表。
     * <p>复用当前用户数据范围与球队名称检索，分页参数由 startPageForApp 解析；
     * 不依赖管理端菜单权限，供比赛 JSON 导入手动选择球队。</p>
     */
    @GetMapping("/getTeamListForApp")
    public TableDataInfo getTeamListForApp(Fx67llDortmundBasicTeam fx67llDortmundBasicTeam) {
        startPageForApp();
        Fx67llDortmundBasicTeam query = fx67llDortmundBasicTeam == null
                ? new Fx67llDortmundBasicTeam() : fx67llDortmundBasicTeam;
        query.setDelFlag("0");
        if (query.getTeamStatus() == null || query.getTeamStatus().trim().isEmpty()) {
            query.setTeamStatus("0");
        }
        return getDataTable(fx67llDortmundBasicTeamService
                .selectFx67llDortmundBasicTeamListForCurrentUser(query));
    }

    /**
     * 导出球队管理列表
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:export')")
    @Log(title = "球队管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Fx67llDortmundBasicTeam fx67llDortmundBasicTeam,
            @RequestParam(value = "exportType", required = false, defaultValue = "excel") String exportType)
            throws IOException {
        List<Fx67llDortmundBasicTeam> list = fx67llDortmundBasicTeamService
                .selectFx67llDortmundBasicTeamListForCurrentUser(fx67llDortmundBasicTeam);
        // JSON 与 SQL 使用同一批当前用户可见、符合页面筛选的数据，避免另建导出查询造成口径漂移。
        if (DortmundExportUtils.isStructured(exportType)) {
            DortmundExportUtils.export(response, "dortmund-team", exportType,
                    "fx67ll_dortmund_team", EXPORT_COLUMNS, list);
            return;
        }
        ExcelUtil<Fx67llDortmundBasicTeam> util = new ExcelUtil<Fx67llDortmundBasicTeam>(Fx67llDortmundBasicTeam.class);
        util.exportExcel(response, list, "球队管理数据");
    }

    /**
     * 获取球队主场、地区/联赛和标签选项。
     * <p>选项目录同时服务球队页和比赛页的共享选择器，因此只要具备任一相关查看或维护权限即可读取；
     * 返回值已合并内置目录与球队表实际值，前端接口失败时回退本地目录。</p>
     */
    @PreAuthorize("@ss.hasAnyPermi('dortmund:team:list,dortmund:team:query,dortmund:team:add,dortmund:team:edit,"
            + "dortmund:match:list,dortmund:match:query,dortmund:match:add,dortmund:match:edit')")
    @GetMapping("/options")
    public AjaxResult options() {
        return success(fx67llDortmundBasicTeamService.selectFx67llDortmundTeamOptions());
    }

    /**
     * 获取球队管理详细信息
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:query')")
    @GetMapping(value = "/{teamId}")
    public AjaxResult getInfo(@PathVariable("teamId") Long teamId) {
        return success(fx67llDortmundBasicTeamService.selectFx67llDortmundBasicTeamDetailForCurrentUser(teamId));
    }

    /**
     * 新增球队管理
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:add')")
    @Log(title = "球队管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Fx67llDortmundBasicTeam fx67llDortmundBasicTeam) {
        return toAjax(fx67llDortmundBasicTeamService.insertFx67llDortmundBasicTeam(fx67llDortmundBasicTeam));
    }

    /**
     * 修改球队管理
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:edit')")
    @Log(title = "球队管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Fx67llDortmundBasicTeam fx67llDortmundBasicTeam) {
        return toAjax(fx67llDortmundBasicTeamService.updateFx67llDortmundBasicTeam(fx67llDortmundBasicTeam));
    }

    /**
     * 删除球队管理
     */
    @PreAuthorize("@ss.hasPermi('dortmund:team:remove')")
    @Log(title = "球队管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{teamIds}")
    public AjaxResult remove(@PathVariable Long[] teamIds) {
        return toAjax(fx67llDortmundBasicTeamService.deleteFx67llDortmundBasicTeamByTeamIds(teamIds));
    }
}
