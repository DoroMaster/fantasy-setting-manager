package com.fantasy.world.service;

import com.fantasy.world.entity.RaceRight;
import com.fantasy.world.entity.RaceRightOption;

import java.util.List;

/** 种族权利业务接口 */
public interface RaceRightService {

    List<RaceRight> listAll();

    RaceRight getById(Long id);

    RaceRight create(RaceRight right);

    RaceRight update(Long id, RaceRight right);

    void delete(Long id);

    RaceRightOption createOption(Long rightId, RaceRightOption option);

    RaceRightOption updateOption(Long rightId, Long optionId, RaceRightOption option);

    void deleteOption(Long rightId, Long optionId);
}
