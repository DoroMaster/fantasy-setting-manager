package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 全局配置变更记录。 */
@Data
@TableName("t_global_config_history")
public class GlobalConfigHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configCode;
    private String oldValue;
    private String newValue;
    private String operator;
    private String reason;
    private LocalDateTime changedAt;
}
