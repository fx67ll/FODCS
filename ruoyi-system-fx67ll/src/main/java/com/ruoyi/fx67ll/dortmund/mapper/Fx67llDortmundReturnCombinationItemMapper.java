package com.ruoyi.fx67ll.dortmund.mapper;

import java.util.List;

import com.ruoyi.fx67ll.dortmund.domain.Fx67llDortmundReturnCombinationItem;
import org.apache.ibatis.annotations.Param;

/**
 * 回报组合明细Mapper接口
 *
 * @author fx67ll
 * @date 2026-11-09
 */
public interface Fx67llDortmundReturnCombinationItemMapper {
    public List<Fx67llDortmundReturnCombinationItem> selectItemsByCombinationId(Long combinationId);

    public int insertFx67llDortmundReturnCombinationItem(
            Fx67llDortmundReturnCombinationItem fx67llDortmundReturnCombinationItem);

    /** 查询单条组合明细并加行锁，供方案手动补充保存复用或删除。 */
    public Fx67llDortmundReturnCombinationItem selectItemByIdForUpdate(Long itemId);

    /** 更新手动补充组合明细的倍率快照、选择类型和排序。 */
    public int updateManualCombinationItem(Fx67llDortmundReturnCombinationItem item);

    /** 删除单条手动补充组合明细，调用方必须先处理其图片引用。 */
    public int deleteItemById(Long itemId);

    /** 删除组合下全部明细，调用方必须先处理图片引用。 */
    public int deleteItemsByCombinationId(Long combinationId);

    /** 覆盖导入时按批次删除组合明细，必须先于组合主表删除。 */
    public int deleteByGenerationId(Long generationId);

    /** 统计引用指定比赛或其倍率的回报组合数量，按组合去重。 */
    public int countCombinationReferencesByMatchId(@Param("matchId") Long matchId);
}
