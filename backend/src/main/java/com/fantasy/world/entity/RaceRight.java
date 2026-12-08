package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 种族权利：阵营中可为种族配置的权利维度，每项权利含多个可选档位。
 * 档位可解锁其他权利（选项 unlockRightIds），形成「前置选项 -> 解锁权利」的依赖链。
 */
@Data
@TableName("t_race_right")
public class RaceRight {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;
    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 可选档位（查询时回填，不落库） */
    @TableField(exist = false)
    private List<RaceRightOption> options;
}
