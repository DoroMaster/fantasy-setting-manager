package com.fantasy.world.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 某个解锁需求节点下可解锁的训练操典、制造图纸与装备强化，供科技树 / 政体 / 文化节点回显。
 */
@Data
public class UnlockReference {

    /** 解锁需求类型：TECH / ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM */
    private String unlockType;
    /** 对应的科技或政体节点 ID */
    private Long unlockNodeId;
    /** 可由该节点解锁的训练操典 */
    private List<Item> drills = new ArrayList<>();
    /** 可由该节点解锁的制造图纸 */
    private List<Item> blueprints = new ArrayList<>();
    /** 可由该节点解锁的装备强化 */
    private List<Item> enhancements = new ArrayList<>();

    public UnlockReference(String unlockType, Long unlockNodeId) {
        this.unlockType = unlockType;
        this.unlockNodeId = unlockNodeId;
    }

    /** 精简条目：节点卡片只需要 ID 与名称 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private Long id;
        private String name;
    }
}
