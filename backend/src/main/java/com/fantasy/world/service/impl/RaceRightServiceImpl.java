package com.fantasy.world.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fantasy.world.common.Era;
import com.fantasy.world.entity.RaceRight;
import com.fantasy.world.entity.RaceRightOption;
import com.fantasy.world.mapper.FactionRaceRightMapper;
import com.fantasy.world.mapper.RaceRightMapper;
import com.fantasy.world.mapper.RaceRightOptionMapper;
import com.fantasy.world.service.RaceRightService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 种族权利业务实现：权利与档位 CRUD、解锁目标校验（禁止自解锁与环）、删除级联清理阵营选择。
 */
@Service
@RequiredArgsConstructor
public class RaceRightServiceImpl implements RaceRightService {

    private final RaceRightMapper rightMapper;
    private final RaceRightOptionMapper optionMapper;
    private final FactionRaceRightMapper factionRightMapper;

    @Override
    public List<RaceRight> listAll() {
        List<RaceRight> rights = rightMapper.selectList(
                Wrappers.lambdaQuery(RaceRight.class).orderByAsc(RaceRight::getSortOrder).orderByAsc(RaceRight::getId));
        for (RaceRight right : rights) {
            right.setOptions(optionMapper.selectByRightId(right.getId()));
        }
        return rights;
    }

    @Override
    public RaceRight getById(Long id) {
        RaceRight right = rightMapper.selectById(id);
        if (right != null) {
            right.setOptions(optionMapper.selectByRightId(id));
        }
        return right;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceRight create(RaceRight right) {
        right.setId(null);
        validateRight(right);
        rightMapper.insert(right);
        return getById(right.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceRight update(Long id, RaceRight right) {
        if (rightMapper.selectById(id) == null) {
            throw new IllegalArgumentException("种族权利不存在，ID: " + id);
        }
        right.setId(id);
        validateRight(right);
        rightMapper.updateById(right);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (rightMapper.selectById(id) == null) {
            return;
        }
        // 清理阵营对该权利各档位的选择
        for (RaceRightOption option : optionMapper.selectByRightId(id)) {
            factionRightMapper.deleteByOptionId(option.getId());
        }
        // 从其他权利的档位中摘除对本权利的解锁引用
        for (RaceRightOption other : optionMapper.selectAllOptions()) {
            List<Long> targets = other.unlockTargets();
            if (targets.remove(id)) {
                other.setUnlockRightIds(toJson(targets));
                optionMapper.updateById(other);
            }
        }
        optionMapper.deleteByRightId(id);
        rightMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceRightOption createOption(Long rightId, RaceRightOption option) {
        if (rightMapper.selectById(rightId) == null) {
            throw new IllegalArgumentException("种族权利不存在，ID: " + rightId);
        }
        option.setId(null);
        option.setRightId(rightId);
        if (option.getEra() == null) {
            option.setEra(Era.TRIBE);
        }
        validateOption(option);
        optionMapper.insert(option);
        return optionMapper.selectById(option.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RaceRightOption updateOption(Long rightId, Long optionId, RaceRightOption option) {
        RaceRightOption existing = optionMapper.selectById(optionId);
        if (existing == null || !rightId.equals(existing.getRightId())) {
            throw new IllegalArgumentException("种族权利档位不存在，ID: " + optionId);
        }
        if (option.getEra() == null) {
            option.setEra(existing.getEra() == null ? Era.TRIBE : existing.getEra());
        }
        option.setId(optionId);
        option.setRightId(rightId);
        validateOption(option);
        optionMapper.updateById(option);
        return optionMapper.selectById(optionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOption(Long rightId, Long optionId) {
        RaceRightOption option = optionMapper.selectById(optionId);
        if (option == null || !rightId.equals(option.getRightId())) {
            return;
        }
        factionRightMapper.deleteByOptionId(optionId);
        optionMapper.deleteById(optionId);
    }

    private void validateRight(RaceRight right) {
        if (!StringUtils.hasText(right.getName()) || !StringUtils.hasText(right.getCode())) {
            throw new IllegalArgumentException("种族权利名称与代号不能为空");
        }
        if (existsCode(right.getCode(), right.getId())) {
            throw new IllegalArgumentException("种族权利代号已存在: " + right.getCode());
        }
    }

    private boolean existsCode(String code, Long excludeId) {
        for (RaceRight item : rightMapper.selectList(null)) {
            if (code.equals(item.getCode()) && (excludeId == null || !excludeId.equals(item.getId()))) {
                return true;
            }
        }
        return false;
    }

    /** 校验档位：名称/代号、解锁目标存在性、不可解锁自身所属权利、不可形成解锁环 */
    private void validateOption(RaceRightOption option) {
        if (!StringUtils.hasText(option.getName()) || !StringUtils.hasText(option.getCode())) {
            throw new IllegalArgumentException("档位名称与代号不能为空");
        }
        if (!Era.isValid(option.getEra())) {
            throw new IllegalArgumentException("时代设置无效，请选择部落 / 城邦 / 帝国 / 工业 / 界域之一");
        }
        List<Long> targets = option.unlockTargets();
        Set<Long> seen = new HashSet<>(targets);
        if (seen.contains(option.getRightId())) {
            throw new IllegalArgumentException("档位不能解锁自身所属的种族权利");
        }
        for (Long targetId : targets) {
            if (rightMapper.selectById(targetId) == null) {
                throw new IllegalArgumentException("解锁的种族权利不存在，ID: " + targetId);
            }
        }
        checkUnlockAcyclic(option.getRightId(), targets);
        option.setUnlockRightIds(toJson(new ArrayList<>(seen)));
    }

    /** 沿解锁链 DFS，若从 target 能解锁回 self 则成环 */
    private void checkUnlockAcyclic(Long selfRightId, List<Long> targets) {
        Set<Long> visited = new HashSet<>();
        List<Long> stack = new ArrayList<>(targets);
        while (!stack.isEmpty()) {
            Long current = stack.remove(stack.size() - 1);
            if (selfRightId.equals(current)) {
                throw new IllegalArgumentException("种族权利解锁关系不能形成循环");
            }
            if (!visited.add(current)) {
                continue;
            }
            for (RaceRightOption option : optionMapper.selectByRightId(current)) {
                stack.addAll(option.unlockTargets());
            }
        }
    }

    /** 序列化 ID 列表为 JSON 数组字符串 */
    private String toJson(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ids.get(i));
        }
        return sb.append("]").toString();
    }
}
