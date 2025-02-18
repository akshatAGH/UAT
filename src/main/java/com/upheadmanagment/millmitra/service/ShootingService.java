/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BagDetailsDTO;
import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.MillUnitConsumtionDTO;
import com.upheadmanagment.millmitra.dto.ShootingDTO;
import com.upheadmanagment.millmitra.dto.records.ShootingInfo;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.Shooting;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.ShootingRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ShootingService {
    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private ModelMapper modelMapper;

    public ShootingDTO createShootingInfo(ShootingDTO shootingDTO) {
        // Collect the mill IDs and find the corresponding mills
        List<Long> millIds = shootingDTO.getMillDetails().stream()
                .map(MillUnitConsumtionDTO::getMillId)
                .toList();

        List<Mill> mills = millRepo.findAllByIdInAndDeletedFalse(millIds);

        // Map the mill ID to its consumption
        Map<Long, BigDecimal> millIdToConsumption = shootingDTO.getMillDetails().stream()
                .collect(Collectors.toMap(MillUnitConsumtionDTO::getMillId, MillUnitConsumtionDTO::getMillBagsQuantity));

        // Map the bag size to bag count for the bag details
        Map<BigDecimal, BigDecimal> bagDetailsMap = shootingDTO.getBagDetails().stream()
                .collect(Collectors.toMap(BagDetailsDTO::getBagSize, BagDetailsDTO::getBagCount));

        // Create a new Shooting entity and set its fields
        Shooting shooting = new Shooting();
        shooting.setMillBagsQuantity(millIdToConsumption);
        shooting.setWholeMeal(shootingDTO.getWholeMeal());
        shooting.setCleaning(shootingDTO.getCleaning());
        shooting.setLight(shootingDTO.getLight());
        shooting.setPowerFactor(shootingDTO.getPowerFactor());
//        shooting.setShootingTime(LocalTime.parse(shootingDTO.getShootingTime()));  // Ensuring proper conversion
        shooting.setShootingTime(shootingDTO.getShootingTime());
        shooting.setDryWheatMoisture(shootingDTO.getDryWheatMoisture());
        shooting.setBagDetails(bagDetailsMap);

        shooting = shootingRepo.save(shooting);

        ShootingDTO shootingResponse = modelMapper.map(shooting, ShootingDTO.class);

        List<MillUnitConsumtionDTO> millDetailsDTO = mills.stream()
                .map(e -> {
                    MillUnitConsumtionDTO millUnitConsumtionDTO = new MillUnitConsumtionDTO();
                    millUnitConsumtionDTO.setMill(millService.mapFromEntity(e));
                    millUnitConsumtionDTO.setMillBagsQuantity(millIdToConsumption.get(e.getId()));
                    return millUnitConsumtionDTO;
                })
                .toList();

        List<BagDetailsDTO> bagDetails = bagDetailsMap.entrySet().stream()
                .map(e -> new BagDetailsDTO(e.getKey(), e.getValue()))
                .toList();

        shootingResponse.setMillDetails(millDetailsDTO);
        shootingResponse.setBagDetails(bagDetails);
        // Return the final DTO
        return shootingResponse;
    }


    public ShootingInfo getShootingInformation() {
        List<MillDTO> mills = millRepo.findAllByDeletedFalse().stream().map(millService::mapFromEntity).toList();
        List<Shooting> shootings = shootingRepo.findAllByDeletedFalse();
        Set<BigDecimal> bags = shootings.stream().map(Shooting::getBagDetails).flatMap(map -> map.values().stream()).collect(Collectors.toSet());
        return new ShootingInfo(mills, List.copyOf(bags));
    }

}
