/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.request_response.production.MillUnitConsumtionDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionLineDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ShootingDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.record.ShootingInfo;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.BagDetailsDTO;
import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.entity.production.Shooting;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import com.upheadmanagment.millmitra.repository.production.ProductionLineRepo;
import com.upheadmanagment.millmitra.repository.production.ShiftIdLogRepo;
import com.upheadmanagment.millmitra.repository.production.ShootingRepo;
import com.upheadmanagment.millmitra.repository.setting.ShiftPropertiesRepo;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ShootingService extends BaseService {
    private static final String SHOOTING_SHIFT_FEATURE = "feature.shooting.shiftwise.enabled";

    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private ProductionLineRepo productionLineRepo;
    @Autowired
    private ProductionLineService productionLineService;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private WheatStockRepo wheatStockRepo;
    @Autowired
    private WheatStockService wheatStockService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FeatureSource featureSource;

    /**
     * getShootingReport - Fetches shooting reports within a specified date range.
     * Retrieves shooting reports based on the provided date range and user IDs.
     *
     * @param fromDate The start date for the report.
     * @param toDate   The end date for the report.
     * @param cron     Indicates if the method is triggered by a cron job.
     * @param userIDS  List of user IDs to filter the report.
     * @return List of ShootingDTO containing the shooting report details.
     */
    @SneakyThrows
    public List<ShootingDTO> getShootingReport(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> userIDS) {
        return getShootingReport(fromDate, toDate, false, userIDS, null);
    }

    @SneakyThrows
    public List<ShootingDTO> getShootingReport(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> userIDS, String shiftId) {
        List<ShootingDTO> shootingDTOS = new ArrayList<>();
        boolean shiftWiseEnabled = featureSource.isEnabled(SHOOTING_SHIFT_FEATURE);
        String millIdsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));

        if (shiftWiseEnabled && StringUtils.hasLength(shiftId)) {
            shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).ifPresent(shiftIdLog -> {
                shootingRepo.findByShiftIdAndAssociatedMillIds(shiftIdLog.getShiftId(), millIdsJson).ifPresent(shooting -> {
                    ShootingDTO shootingDTO = this.mapFromShootingReport(shooting);
                    shootingDTO.setConsumptionFrom(shiftIdLog.getStartTime());
                    shootingDTO.setConsumptionTo(shiftIdLog.getEndTime());
                    shootingDTOS.add(shootingDTO);
                });
            });
            return shootingDTOS;
        }

        shiftIdLogRepo.findAllByEndTimeBetween(fromDate, toDate).forEach(shiftIdLog -> {
            shootingRepo.findByShiftIdAndAssociatedMillIds(shiftIdLog.getShiftId(), millIdsJson).ifPresent(shooting -> {
                ShootingDTO shootingDTO = this.mapFromShootingReport(shooting);
                shootingDTO.setConsumptionFrom(shiftIdLog.getStartTime());
                shootingDTO.setConsumptionTo(shiftIdLog.getEndTime());
                shootingDTOS.add(shootingDTO);
            });
        });
        return shootingDTOS;
    }

    /**
     * createShootingInfo - Creates a new shooting record.
     * Creates a shooting record with the provided details and updates the wheat stock consumption.
     *
     * @param shootingDTO The ShootingDTO containing shooting details.
     * @return ShootingDTO containing the saved shooting details.
     * @throws InvalidArgumentException If a shooting report already exists for the shift.
     */
    @Transactional
    public ShootingDTO createShootingInfo(ShootingDTO shootingDTO) throws InvalidArgumentException, JsonProcessingException {
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        boolean shiftWiseEnabled = featureSource.isEnabled(SHOOTING_SHIFT_FEATURE);

        if (shiftWiseEnabled && StringUtils.hasLength(shootingDTO.getShiftId())) {
            boolean validShift = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shootingDTO.getShiftId()).isPresent();
            if (!validShift) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
            }
        } else {
            String shiftId = getShiftIdFromTime(LocalDateTime.now());
            if (StringUtils.hasLength(shiftId)) {
                shootingDTO.setShiftId(shiftId);
            }
        }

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

        if (shootingRepo.existsByShiftIdAndAssociatedMillIds(shooting.getShiftId(), millJson))
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.shooting.report.exists", null));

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

        return this.mapFromShootingReport(shooting);
    }

    /**
     * updateShootingInfo - Updates existing shooting record.
     * Updates the provided list of shooting record with new details.
     *
     * @param shootings List of ShootingDTO containing updated shooting details.
     * @return List of ShootingDTO containing the updated shooting record.
     */
    @Transactional
    public List<ShootingDTO> updateShootingInfo(List<ShootingDTO> shootings) {
        List<ShootingDTO> shootingDTOS = new ArrayList<>();
        for (ShootingDTO shootingDTO : shootings) {
            Shooting shooting = shootingRepo.findById(shootingDTO.getId())
                    .orElse(null);

            if (Objects.isNull(shooting))
                continue;

            PartialUpdateUtil.updateIfNotNull(shootingDTO.getWholeMeal(), shooting::setWholeMeal);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getCleaning(), shooting::setCleaning);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getLight(), shooting::setLight);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getPowerFactor(), shooting::setPowerFactor);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getShootingTime(), shooting::setShootingTime);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getDryWheatMoisture(), shooting::setDryWheatMoisture);
            PartialUpdateUtil.updateIfNotNull(shootingDTO.getWheatMoisture(), shooting::setWheatMoisture);

            if (shootingDTO.getMillDetails() != null) {
                Map<Long, BigDecimal> millIdToConsumption = shootingDTO.getMillDetails().stream()
                        .collect(Collectors.toMap(MillUnitConsumtionDTO::getMillId, MillUnitConsumtionDTO::getMillBagsQuantity));
                shooting.setMillBagsQuantity(millIdToConsumption);
            }
            if (shootingDTO.getBagDetails() != null) {
                Map<BigDecimal, BigDecimal> bagDetailsMap = shootingDTO.getBagDetails().stream()
                        .collect(Collectors.toMap(BagDetailsDTO::getBagSize, BagDetailsDTO::getBagCount));
                shooting.setBagDetails(bagDetailsMap);
            }

            // Notice: We purposely do not update the shift id here.
            // Example of what you would normally do if you wanted to update shift id:
            // PartialUpdateUtil.updateIfNotNull(shootingDTO.getShiftId(), shooting::setShiftId);

            shooting = shootingRepo.save(shooting);
            shootingDTOS.add(mapFromShootingReport(shooting));
        }
        return shootingDTOS;
    }

    /**
     * getShooting - Maps shooting details to a Shooting entity.
     * Maps the provided shooting details, mill consumption, and bag details to a Shooting entity.
     *
     * @param shootingDTO         The ShootingDTO containing shooting details.
     * @param millIdToConsumption Map of mill IDs to their consumption values.
     * @param bagDetailsMap       Map of bag sizes to their counts.
     * @return Shooting entity containing the mapped details.
     */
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
        shooting.setWheatMoisture(shootingDTO.getWheatMoisture());
        shooting.setBagDetails(bagDetailsMap);
        return shooting;
    }

    /**
     * getShootingInformation - Retrieves shooting information.
     * Fetches production line details and unique bag details from shooting record.
     *
     * @return ShootingInfo containing production line and bag details.
     */
    public ShootingInfo getShootingInformation() {

        List<ProductionLineDTO> productionLineDTOS = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(productionLineService::mapFromProductionLineEntity).toList();
        List<Shooting> shootings = shootingRepo.findAllByDeletedFalse();
        Set<BigDecimal> bags = shootings.stream().map(Shooting::getBagDetails).flatMap(map -> map.values().stream()).collect(Collectors.toSet());
        return new ShootingInfo(productionLineDTOS, List.copyOf(bags));
    }

    /**
     * getShiftIdFromTime - Retrieves the shift ID based on the provided time.
     * Determines the shift ID for the given time using shift properties and logs.
     *
     * @param localDateTime The time for which the shift ID is to be determined.
     * @return String containing the shift ID, or null if not found.
     */
    private String getShiftIdFromTime(LocalDateTime localDateTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (shiftProperties == null) {
            return null;
        }
        localDateTime = localDateTime.toLocalDate().atTime(shiftProperties.getFromHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

}
