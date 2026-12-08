package com.fantasy.world.service;

import com.fantasy.world.entity.FaithSectRelation;

import java.util.List;

/** 派系关系：分歧度计算、外交关系维护与异端判定 */
public interface FaithSectRelationService {

    /** 以指定派系为视角列出它的全部关系（回填对方信息） */
    List<FaithSectRelation> listForSect(Long sectId);

    /** 新建或更新两个派系之间的关系；态度为异端时需同信仰且分歧度不低于 50 */
    FaithSectRelation save(Long sectId, Long targetSectId, String attitude, String note);

    /** 删除两个派系之间的关系 */
    void delete(Long sectId, Long targetSectId);

    /** 重算某个派系参与的所有关系的分歧度 */
    void recalculateForSect(Long sectId);

    /** 重算某信仰内派系之间全部关系的分歧度（正统标记变动后调用） */
    void recalculateForFaith(Long faithId);

    /** 重算全部关系（经典库或价值观库整体调整后调用） */
    void recalculateAll();

    /** 派系删除时清理其全部关系 */
    void removeSect(Long sectId);
}
