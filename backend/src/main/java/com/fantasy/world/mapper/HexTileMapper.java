package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.HexTile;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 六边形地块数据访问层
 */
@Mapper
public interface HexTileMapper extends BaseMapper<HexTile> {

    /**
     * 按 (world_id, col_no, row_no) 唯一键批量 upsert。
     */
    @Insert({
            "<script>",
            "INSERT INTO t_hex_tile (world_id, col_no, row_no, terrain, landform, resources, landmark, river_edges, note) VALUES",
            "<foreach collection='tiles' item='t' separator=','>",
            "(#{t.worldId}, #{t.col}, #{t.rowNo}, #{t.terrain}, #{t.landform}, #{t.resources}, #{t.landmark}, #{t.riverEdges}, #{t.note})",
            "</foreach>",
            "ON DUPLICATE KEY UPDATE",
            "terrain = VALUES(terrain), landform = VALUES(landform),",
            "resources = VALUES(resources), landmark = VALUES(landmark), river_edges = VALUES(river_edges),",
            "note = VALUES(note), updated_at = NOW()",
            "</script>"
    })
    int upsertBatch(@Param("tiles") List<HexTile> tiles);

    /** 每个行省的成员地块数，用于行省列表展示 */
    @Select("SELECT province_id AS provinceId, COUNT(*) AS tileCount FROM t_hex_tile "
            + "WHERE world_id = #{worldId} AND province_id IS NOT NULL GROUP BY province_id")
    List<Map<String, Object>> countByProvince(@Param("worldId") Long worldId);

    /** 批量划入行省：直接覆盖原归属，仅更新 province_id，不动地形/地貌/资源 */
    @Update({
            "<script>",
            "UPDATE t_hex_tile SET province_id = #{provinceId}, updated_at = NOW()",
            "WHERE world_id = #{worldId} AND (col_no, row_no) IN",
            "<foreach collection='tiles' item='t' open='(' separator=',' close=')'>(#{t.col}, #{t.row})</foreach>",
            "</script>"
    })
    int assignProvinceBatch(@Param("worldId") Long worldId,
                            @Param("provinceId") Long provinceId,
                            @Param("tiles") List<com.fantasy.world.dto.HexTileUpdate> tiles);

    /** 批量移出行省：只清空当前行省的成员，不影响其他行省 */
    @Update({
            "<script>",
            "UPDATE t_hex_tile SET province_id = NULL, updated_at = NOW()",
            "WHERE world_id = #{worldId} AND province_id = #{provinceId} AND (col_no, row_no) IN",
            "<foreach collection='tiles' item='t' open='(' separator=',' close=')'>(#{t.col}, #{t.row})</foreach>",
            "</script>"
    })
    int unassignProvinceBatch(@Param("worldId") Long worldId,
                              @Param("provinceId") Long provinceId,
                              @Param("tiles") List<com.fantasy.world.dto.HexTileUpdate> tiles);

    /** 每个定居点的成员地块数，用于定居点列表展示 */
    @Select("SELECT settlement_id AS settlementId, COUNT(*) AS tileCount FROM t_hex_tile "
            + "WHERE world_id = #{worldId} AND settlement_id IS NOT NULL GROUP BY settlement_id")
    List<Map<String, Object>> countBySettlement(@Param("worldId") Long worldId);

    /** 批量划入定居点：直接覆盖原归属，仅更新 settlement_id */
    @Update({
            "<script>",
            "UPDATE t_hex_tile SET settlement_id = #{settlementId}, updated_at = NOW()",
            "WHERE world_id = #{worldId} AND (col_no, row_no) IN",
            "<foreach collection='tiles' item='t' open='(' separator=',' close=')'>(#{t.col}, #{t.row})</foreach>",
            "</script>"
    })
    int assignSettlementBatch(@Param("worldId") Long worldId,
                              @Param("settlementId") Long settlementId,
                              @Param("tiles") List<com.fantasy.world.dto.HexTileUpdate> tiles);

    /** 批量移出定居点：只清空当前定居点的成员 */
    @Update({
            "<script>",
            "UPDATE t_hex_tile SET settlement_id = NULL, updated_at = NOW()",
            "WHERE world_id = #{worldId} AND settlement_id = #{settlementId} AND (col_no, row_no) IN",
            "<foreach collection='tiles' item='t' open='(' separator=',' close=')'>(#{t.col}, #{t.row})</foreach>",
            "</script>"
    })
    int unassignSettlementBatch(@Param("worldId") Long worldId,
                                @Param("settlementId") Long settlementId,
                                @Param("tiles") List<com.fantasy.world.dto.HexTileUpdate> tiles);
}
