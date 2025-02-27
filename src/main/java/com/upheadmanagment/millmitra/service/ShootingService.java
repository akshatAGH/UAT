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
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private WheatStockRepo wheatStockRepo;
    @Autowired
    private WheatStockService wheatStockService;

    public List<ShootingDTO> getShootingReport(LocalDateTime fromDate, LocalDateTime toDate) {
        List<Mill> mills = millRepo.findAllByDeletedFalse();
        List<ShootingDTO> shootingDTOS = new ArrayList<>();
        shiftIdLogRepo.findAllByEndTimeBetween(fromDate, toDate).forEach(shiftIdLog -> {
            shootingRepo.findByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).ifPresent(shooting -> {
                ShootingDTO shootingDTO = this.mapFromShootingReport(shooting, mills);
                shootingDTO.setConsumptionFrom(shiftIdLog.getStartTime());
                shootingDTO.setConsumptionTo(shiftIdLog.getEndTime());
                shootingDTOS.add(shootingDTO);
            });
        });
        return shootingDTOS;
    }

    @Transactional
    public ShootingDTO createShootingInfo(ShootingDTO shootingDTO) throws InvalidArgumentException {
        String shiftId = getShiftIdFromTime(LocalDateTime.now());
        if (StringUtils.hasLength(shiftId))
            shootingDTO.setShiftId(shiftId);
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

        BigDecimal totalBags = bagDetailsMap.entrySet().stream()
                .map(e -> e.getKey().multiply(e.getValue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Shooting shooting = getShooting(shootingDTO, millIdToConsumption, bagDetailsMap);

        if (shootingRepo.existsByShiftIdAndDeletedFalse(shooting.getShiftId()))
            throw new InvalidArgumentException("Shooting already exists");

        WheatStockEntity wheatStockEntity = wheatStockRepo.findByCreatedAtBetween(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now())
                .orElse(WheatStockEntity.builder()
                        .opening(wheatStockService.getOpeningStock())
                        .build());
        if (wheatStockEntity.getConsumed() != null)
            wheatStockEntity.setConsumed(wheatStockEntity.getConsumed().add(totalBags));
        else
            wheatStockEntity.setConsumed(totalBags);
        wheatStockRepo.save(wheatStockEntity);

        shooting = shootingRepo.save(shooting);

        return this.mapFromShootingReport(shooting, mills);
    }

    private Shooting getShooting(ShootingDTO shootingDTO, Map<Long, BigDecimal> millIdToConsumption, Map<BigDecimal, BigDecimal> bagDetailsMap) {
        Shooting shooting = new Shooting();
        shooting.setMillBagsQuantity(millIdToConsumption);
        shooting.setWholeMeal(shootingDTO.getWholeMeal());
        shooting.setCleaning(shootingDTO.getCleaning());
        shooting.setShiftId(shootingDTO.getShiftId());
        shooting.setLight(shootingDTO.getLight());
        shooting.setPowerFactor(shootingDTO.getPowerFactor());
        shooting.setShootingTime(shootingDTO.getShootingTime());  // Ensuring proper conversion
        shooting.setDryWheatMoisture(shootingDTO.getDryWheatMoisture());
        shooting.setBagDetails(bagDetailsMap);
        return shooting;
    }

    public ShootingInfo getShootingInformation() {
        List<MillDTO> mills = millRepo.findAllByDeletedFalse().stream().map(millService::mapFromEntity).toList();
        List<Shooting> shootings = shootingRepo.findAllByDeletedFalse();
        Set<BigDecimal> bags = shootings.stream().map(Shooting::getBagDetails).flatMap(map -> map.values().stream()).collect(Collectors.toSet());
        return new ShootingInfo(mills, List.copyOf(bags));
    }

    public ShootingDTO mapFromShootingReport(Shooting shooting, List<Mill> ignoredMills) {
        List<Mill> mills = millRepo.findAll();
        ShootingDTO shootingResponse = modelMapper.map(shooting, ShootingDTO.class);

        List<MillUnitConsumtionDTO> millDetailsDTO = shooting.getMillBagsQuantity().entrySet().stream()
                .map(e -> {
                    MillUnitConsumtionDTO millUnitConsumtionDTO = new MillUnitConsumtionDTO();
                    Mill mill = mills.stream().filter(m -> m.getId().equals(e.getKey())).findFirst().orElse(null);
                    millUnitConsumtionDTO.setMill(millService.mapFromEntity(mill));
                    millUnitConsumtionDTO.setMillBagsQuantity(e.getValue());
                    return millUnitConsumtionDTO;
                })
                .toList();

        List<BagDetailsDTO> bagDetails = shooting.getBagDetails().entrySet().stream()
                .map(e -> new BagDetailsDTO(e.getKey(), e.getValue()))
                .toList();

        shootingResponse.setMillDetails(millDetailsDTO);
        shootingResponse.setBagDetails(bagDetails);

        return shootingResponse;
    }

    private String getShiftIdFromTime(LocalDateTime localDateTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (shiftProperties == null) {
            return null;
        }
        localDateTime = localDateTime.toLocalDate().atTime(shiftProperties.getToHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

}
