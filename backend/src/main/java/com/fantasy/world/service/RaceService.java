package com.fantasy.world.service;

import com.fantasy.world.entity.Race;

import java.util.List;

/** 种族业务接口 */
public interface RaceService {

    List<Race> listAll();

    Race getById(Long id);

    Race create(Race race);

    Race update(Long id, Race race);

    void delete(Long id);
}
