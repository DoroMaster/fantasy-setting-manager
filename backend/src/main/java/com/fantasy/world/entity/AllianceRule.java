package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 联盟规则：纯文字条目。 */
@Data
@TableName("t_alliance_rule")
public class AllianceRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long allianceId;
    private String content;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
