package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营信仰构成：某阵营登记一个派系、占比与官方态度。
 *
 * <p>占比合计必须为 100；主流派系由占比与所属信仰层级派生，reference_level 为派生结果缓存。faith_id 为派系所属信仰。</p>
 */
@Data
@TableName("t_faction_faith")
public class FactionFaithReference {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long factionId;

    /** 派系所属信仰 ID */
    private Long faithId;

    /** 登记的派系 ID */
    private Long sectId;

    /** 派生结果缓存：MAIN 主流 / PARTIAL 其他 */
    private String referenceLevel;

    /** 信仰占比（0~100），同一阵营合计必须为 100 */
    private Integer ratio;

    /** 阵营态度：STATE 国教 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 / BANNED 清除 */
    private String attitude;

    /** 说明 */
    private String note;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
