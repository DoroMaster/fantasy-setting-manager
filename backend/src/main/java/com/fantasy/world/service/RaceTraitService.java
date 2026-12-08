package com.fantasy.world.service;

import com.fantasy.world.entity.RaceTrait;

import java.util.List;

/** 种族特性业务接口 */
public interface RaceTraitService {

    List<RaceTrait> listAll();

    RaceTrait getById(Long id);

    RaceTrait create(RaceTrait trait);

    RaceTrait update(Long id, RaceTrait trait);

    void delete(Long id);
}
