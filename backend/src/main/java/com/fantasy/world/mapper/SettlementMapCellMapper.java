package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.SettlementMapCell;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SettlementMapCellMapper extends BaseMapper<SettlementMapCell> {

    /** 将若干格子归入指定建筑实例（仅更新仍为空或已属于该实例的格子） */
    @Update({"<script>",
            "UPDATE t_settlement_map_cell SET instance_id = #{instanceId}, updated_at = NOW()",
            "WHERE map_id = #{mapId} AND (",
            "<foreach collection='cells' item='c' separator=' OR '>",
            "(col_no = #{c.col} AND row_no = #{c.row})",
            "</foreach>",
            ")",
            "</script>"})
    int assignCells(@Param("mapId") Long mapId, @Param("instanceId") Long instanceId,
                    @Param("cells") List<?> cells);

    /** 将若干格子从建筑实例移出（仅移动属于该实例的格子） */
    @Update({"<script>",
            "UPDATE t_settlement_map_cell SET instance_id = NULL, updated_at = NOW()",
            "WHERE map_id = #{mapId} AND instance_id = #{instanceId} AND (",
            "<foreach collection='cells' item='c' separator=' OR '>",
            "(col_no = #{c.col} AND row_no = #{c.row})",
            "</foreach>",
            ")",
            "</script>"})
    int unassignCells(@Param("mapId") Long mapId, @Param("instanceId") Long instanceId,
                      @Param("cells") List<?> cells);

    /** 清空某个实例占用的一切格子 */
    @Update("UPDATE t_settlement_map_cell SET instance_id = NULL, updated_at = NOW() WHERE map_id = #{mapId} AND instance_id = #{instanceId}")
    int clearInstance(@Param("mapId") Long mapId, @Param("instanceId") Long instanceId);

    /** 批量写入格子（六环地图每世界格 127 子格，需批量提交） */
    @Insert({"<script>",
            "INSERT INTO t_settlement_map_cell (map_id, col_no, row_no, world_col, world_row, sub_q, sub_r, terrain, landform, river_edges, instance_id, district_id, created_at, updated_at) VALUES ",
            "<foreach collection='cells' item='c' separator=','>",
            "(#{c.mapId}, #{c.col}, #{c.rowNo}, #{c.worldCol}, #{c.worldRow}, #{c.subQ}, #{c.subR}, #{c.terrain}, #{c.landform}, #{c.riverEdges}, #{c.instanceId}, #{c.districtId}, NOW(), NOW())",
            "</foreach>",
            "</script>"})
    int batchInsert(@Param("cells") List<SettlementMapCell> cells);
}
