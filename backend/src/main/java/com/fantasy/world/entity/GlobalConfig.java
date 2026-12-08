package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 全局业务配置：跨模块、会影响计算结果的规则参数。 */
@Data
@TableName("t_global_config")
public class GlobalConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String category;
    private String code;
    private String name;
    private String description;
    private String valueType;
    private String valueJson;
    private String defaultJson;
    private String schemaKey;
    private java.math.BigDecimal minValue;
    private java.math.BigDecimal maxValue;
    private String unit;
    private String optionsJson;
    private String impactModules;
    private String riskLevel;
    private String mode;
    private Boolean enabled;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
