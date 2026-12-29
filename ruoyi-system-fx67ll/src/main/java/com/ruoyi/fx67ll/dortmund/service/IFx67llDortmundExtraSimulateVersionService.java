package com.ruoyi.fx67ll.dortmund.service;

import java.util.List;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundExtraSimulateVersion;

/**
 * 外快盈亏数值模拟版本记录Service接口
 *
 * @author fx67ll
 * @date 2026-09-11
 */
public interface IFx67llDortmundExtraSimulateVersionService {
    /**
     * 查询外快盈亏数值模拟版本记录列表
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录
     * @return 外快盈亏数值模拟版本记录集合
     */
    public List<Fx67llDortmundExtraSimulateVersion> selectFx67llDortmundExtraSimulateVersionList(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 按当前用户数据范围查询外快盈亏数值模拟版本记录列表
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录
     * @return 当前用户可访问的外快盈亏数值模拟版本记录集合
     */
    public List<Fx67llDortmundExtraSimulateVersion> selectFx67llDortmundExtraSimulateVersionListForCurrentUser(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 查询外快盈亏数值模拟版本记录列表（仅本人）
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录
     * @return 外快盈亏数值模拟版本记录集合
     */
    public List<Fx67llDortmundExtraSimulateVersion> selectFx67llDortmundExtraSimulateVersionListByUserId(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 新增外快盈亏数值模拟版本记录（版本序号按用户自动递增）
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录
     * @return 结果
     */
    public int insertFx67llDortmundExtraSimulateVersion(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 修改外快盈亏数值模拟版本记录（用于版本启用停用）
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录
     * @return 结果
     */
    public int updateFx67llDortmundExtraSimulateVersion(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 作废外快盈亏数值模拟版本记录（软删除，作废后不在列表中展示）
     *
     * @param fx67llDortmundExtraSimulateVersion 外快盈亏数值模拟版本记录（需携带版本ID）
     * @return 结果
     */
    public int invalidateFx67llDortmundExtraSimulateVersion(Fx67llDortmundExtraSimulateVersion fx67llDortmundExtraSimulateVersion);

    /**
     * 根据版本ID查询外快盈亏数值模拟版本记录
     *
     * @param versionId 版本ID
     * @return 外快盈亏数值模拟版本记录
     */
    public Fx67llDortmundExtraSimulateVersion selectFx67llDortmundExtraSimulateVersionById(Long versionId);

    /**
     * 提供给 APP 按主键查询外快盈亏数值模拟版本记录（由 APP 入口自行校验本人归属）
     *
     * @param versionId 版本ID
     * @return 外快盈亏数值模拟版本记录
     */
    public Fx67llDortmundExtraSimulateVersion selectFx67llDortmundExtraSimulateVersionByIdForApp(Long versionId);
}
