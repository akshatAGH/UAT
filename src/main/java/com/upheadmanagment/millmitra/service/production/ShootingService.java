/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.production.MillUnitConsumtionDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionLineDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ShootingDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.record.ShootingInfo;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.BagDetailsDTO;
import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.entity.production.Shooting;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import com.upheadmanagment.millmitra.repository.production.ProductionLineRepo;
import com.upheadmanagment.millmitra.repository.production.ShiftIdLogRepo;
import com.upheadmanagment.millmitra.repository.production.ShootingRepo;
import com.upheadmanagment.millmitra.repository.setting.ShiftPropertiesRepo;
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
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ShootingService extends BaseService {
    private static final String FEATURE_SHIFT_WISE_REPORT = "feature.shooting.shift_wise_shooting_report.enabled";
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
    public List<ShootingDTO> getShootingReport(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> userIDS,
                                               String requestedShiftId, String requestedShiftName) {
        List<ShootingDTO> shootingDTOS = new ArrayList<>();
        LocalDateTime normalizedFromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now().toLocalDate().atStartOfDay());
        LocalDateTime normalizedToDate = Objects.requireNonNullElse(toDate, normalizedFromDate.toLocalDate().atTime(23, 59, 59));
        if (normalizedFromDate.isAfter(normalizedToDate)) {
            LocalDateTime temp = normalizedFromDate;
            normalizedFromDate = normalizedToDate;
            normalizedToDate = temp;
        }

        boolean shiftWiseEnabled = featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT);
        Shift requestedShift = shiftWiseEnabled ? parseShift(requestedShiftName) : null;
        String normalizedRequestedShiftId = shiftWiseEnabled && StringUtils.hasLength(requestedShiftId)
                ? requestedShiftId.trim()
                : null;
        List<ShiftProperties> configuredShifts = shiftWiseEnabled ? shiftPropertiesRepo.findAllByDeletedFalse() : List.of();
        String millJson = objectMapper.writeValueAsString(resolveMillIdsForShootingReport(userIDS));

        shiftIdLogRepo.findAllByEndTimeBetween(normalizedFromDate, normalizedToDate).forEach(shiftIdLog -> {
            Shift mappedShift = resolveShiftFromLog(shiftIdLog, configuredShifts);
            if (!isShiftLogSelected(shiftIdLog, normalizedRequestedShiftId, requestedShift, mappedShift, shiftWiseEnabled)) {
                return;
            }

            shootingRepo.findByShiftIdAndAssociatedMillIds(
                    shiftIdLog.getShiftId(),
                    millJson
            ).ifPresent(shooting -> {
                ShootingDTO shootingDTO = this.mapFromShootingReport(shooting);
                shootingDTO.setConsumptionFrom(shiftIdLog.getStartTime());
                shootingDTO.setConsumptionTo(shiftIdLog.getEndTime());
                shootingDTO.setShiftName(mappedShift != null ? mappedShift.name() : null);
                shootingDTOS.add(shootingDTO);
            });
        });
        return shootingDTOS;
    }

    /**
     * getShootingReportResponse - Returns the shooting report in the appropriate format based on the feature flag.
     * <p>
     * When {@code FEATURE_SHIFT_WISE_REPORT} is enabled the system supports two reports per day
     * (one per shift) and the response is a {@code List<ShootingDTO>}.
     * When the feature is disabled only a single whole-day report exists and the response is a
     * single {@code ShootingDTO} (or {@code null} if none found).
     *
     * @param fromDate           The start of the date range.
     * @param toDate             The end of the date range.
     * @param cron               Whether called from a cron job.
     * @param userIDS            Optional list of user / mill IDs to filter.
     * @param requestedShiftId   Optional shift ID filter.
     * @param requestedShiftName Optional shift name filter.
     * @return {@code List<ShootingDTO>} when feature is ON; {@code ShootingDTO} (or {@code null}) when feature is OFF.
     */
    @SneakyThrows
    public Object getShootingReportResponse(LocalDateTime fromDate, LocalDateTime toDate, boolean cron,
                                            List<Long> userIDS, String requestedShiftId, String requestedShiftName) {
        List<ShootingDTO> list = getShootingReport(fromDate, toDate, cron, userIDS, requestedShiftId, requestedShiftName);
        if (featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT)) {
            return list;
        }
        return list.isEmpty() ? null : list.get(0);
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

        String shiftId;
        if (featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT) && StringUtils.hasLength(shootingDTO.getShiftId())) {
            // Feature ON + client provided shiftId → validate it exists
            shiftId = shootingDTO.getShiftId().trim();
            shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId)
                    .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("global.shift.not.found", null)));
        } else {
            // Feature OFF or no shiftId provided → resolve/create ShiftIdLog for current time.
            // This mirrors ProductionService.getShiftId() so both use the exact same ShiftIdLog,
            // preventing the mismatch that occurred when createShootingInfo() returned null and
            // the production-report endpoint then created a fresh ShiftIdLog with a different UUID.
            ShiftIdLog resolvedLog = findOrCreateCurrentShiftIdLog(LocalDateTime.now());
            shiftId = resolvedLog.getShiftId();
        }
        shootingDTO.setShiftId(shiftId);

        // When feature is disabled, shift must always be null (whole-day single report)
        if (!featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT)) {
            shootingDTO.setShift(null);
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

        if (shootingDTO.getId() != null) {
            Shooting existing = shootingRepo.findById(shootingDTO.getId()).orElse(null);
            if (existing == null || existing.isDeleted()) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("global.shooting.report.not.found", null));
            }
            mapToExistingShooting(existing, shootingDTO, millIdToConsumption, bagDetailsMap);
            return this.mapFromShootingReport(shootingRepo.save(existing));
        }

        Optional<Shooting> existingByScope = shootingRepo.findByShiftIdAndAssociatedMillIds(shootingDTO.getShiftId(), millJson);
        if (existingByScope.isPresent()) {
            Shooting shooting = existingByScope.get();
            mapToExistingShooting(shooting, shootingDTO, millIdToConsumption, bagDetailsMap);
            return this.mapFromShootingReport(shootingRepo.save(shooting));
        }

        Shooting shooting = getShooting(shootingDTO, millIdToConsumption, bagDetailsMap);

        LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(LocalDateTime.now().toLocalDate());
        WheatStockEntity wheatStockEntity = wheatStockRepo.findByCreatedAtBetween(dayStart, LocalDateTime.now())
                .orElseGet(() -> {
                    WheatStockEntity created = WheatStockEntity.builder()
                            .opening(wheatStockService.getOpeningStock())
                            .build();
                    created.assignBusinessDate(dayStart);
                    return created;
                });
        if (wheatStockEntity.getConsumed() != null)
            wheatStockEntity.setConsumed(wheatStockEntity.getConsumed().add(totalBags));
        else
            wheatStockEntity.setConsumed(totalBags);
        wheatStockRepo.save(wheatStockEntity);

        shooting = shootingRepo.save(shooting);

        return this.mapFromShootingReport(shooting);
    }

    private void mapToExistingShooting(Shooting shooting, ShootingDTO shootingDTO,
                                       Map<Long, BigDecimal> millIdToConsumption,
                                       Map<BigDecimal, BigDecimal> bagDetailsMap) {
        shooting.setMillBagsQuantity(millIdToConsumption);
        shooting.setWholeMeal(shootingDTO.getWholeMeal());
        shooting.setCleaning(shootingDTO.getCleaning());
        shooting.setShiftId(shootingDTO.getShiftId());
        shooting.setShift(shootingDTO.getShift());
        shooting.setLight(shootingDTO.getLight());
        shooting.setPowerFactor(shootingDTO.getPowerFactor());
        shooting.setShootingTime(shootingDTO.getShootingTime());
        shooting.setDryWheatMoisture(shootingDTO.getDryWheatMoisture());
        shooting.setWheatMoisture(shootingDTO.getWheatMoisture());
        shooting.setBagDetails(bagDetailsMap);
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
        shooting.setShift(shootingDTO.getShift());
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
     * findOrCreateCurrentShiftIdLog - Finds or creates the ShiftIdLog that covers the given time.
     * <p>
     * This replicates the logic in {@code ProductionService.getShiftId()} so that the shooting
     * record is always associated with the exact same ShiftIdLog UUID that the production-report
     * endpoint will use, even when the ShiftIdLog has not been created yet.
     *
     * @param now The current date/time.
     * @return The existing or newly-created ShiftIdLog.
     */
    private ShiftIdLog findOrCreateCurrentShiftIdLog(LocalDateTime now) {
        return shiftIdLogRepo.findShiftLogByTime(now).orElseGet(() -> {
            LocalDateTime startTime = computeProductionDayStart(now);
            LocalDateTime endTime = computeProductionDayEnd(now).minusSeconds(1);
            return shiftIdLogRepo.save(ShiftIdLog.builder()
                    .startTime(startTime)
                    .endTime(endTime)
                    .build());
        });
    }

    /**
     * Computes the start time of the production day that contains {@code requestTime}.
     * The production day starts at the starting shift's {@code fromHour}.
     */
    private LocalDateTime computeProductionDayStart(LocalDateTime requestTime) {
        ShiftProperties starting = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse().orElse(null);
        if (starting == null) return requestTime.toLocalDate().atStartOfDay();
        LocalDateTime shiftStart = requestTime.toLocalDate().atTime(starting.getFromHour());
        // If the request time is before today's shift start, the production day started yesterday
        return requestTime.isBefore(shiftStart) ? shiftStart.minusDays(1) : shiftStart;
    }

    /**
     * Computes the end time of the production day that contains {@code requestTime}.
     * The production day ends at the non-starting shift's {@code toHour} on the appropriate date.
     */
    private LocalDateTime computeProductionDayEnd(LocalDateTime requestTime) {
        ShiftProperties starting = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse().orElse(null);
        ShiftProperties ending = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (starting == null || ending == null) {
            return requestTime.toLocalDate().atTime(23, 59, 59).plusSeconds(1); // fallback: end of day
        }
        long startingHours = shiftDurationHours(starting.getFromHour(), starting.getToHour());
        long endingHours = shiftDurationHours(ending.getFromHour(), ending.getToHour());
        LocalDateTime prodDayStart = computeProductionDayStart(requestTime);
        // Advance by the total combined shift duration, then snap to the ending shift's toHour
        return prodDayStart.plusHours(startingHours + endingHours)
                .toLocalDate()
                .atTime(ending.getToHour());
    }

    /**
     * Returns the absolute duration in whole hours between two {@link LocalTime} values.
     * Handles overnight shifts (where {@code from} > {@code to}) by adding 24 h.
     */
    private long shiftDurationHours(LocalTime from, LocalTime to) {
        long seconds = java.time.Duration.between(from, to).getSeconds();
        if (seconds <= 0) seconds += 24L * 3600; // overnight shift
        return seconds / 3600;
    }

    private Shift parseShift(String shiftName) {
        if (!StringUtils.hasLength(shiftName)) {
            return null;
        }
        try {
            return Shift.valueOf(shiftName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean isShiftLogSelected(ShiftIdLog shiftIdLog,
                                       String requestedShiftId,
                                       Shift requestedShift,
                                       Shift mappedShift,
                                       boolean shiftWiseEnabled) {
        if (!shiftWiseEnabled) {
            return true;
        }
        if (StringUtils.hasLength(requestedShiftId) && !Objects.equals(shiftIdLog.getShiftId(), requestedShiftId)) {
            return false;
        }
        return requestedShift == null || requestedShift == mappedShift;
    }

    private Shift resolveShiftFromLog(ShiftIdLog shiftIdLog, List<ShiftProperties> configuredShifts) {
        if (configuredShifts.isEmpty()) {
            return null;
        }
        LocalDateTime startTime = shiftIdLog.getStartTime();
        if (startTime == null) {
            return null;
        }
        return configuredShifts.stream()
                .filter(shiftProperties -> isInShiftWindow(startTime.toLocalTime(), shiftProperties.getFromHour(), shiftProperties.getToHour()))
                .map(ShiftProperties::getShift)
                .findFirst()
                .orElse(null);
    }

    private boolean isInShiftWindow(java.time.LocalTime reportTime, java.time.LocalTime fromHour, java.time.LocalTime toHour) {
        if (reportTime == null || fromHour == null || toHour == null) {
            return false;
        }
        if (fromHour.equals(toHour)) {
            return true;
        }
        if (fromHour.isBefore(toHour)) {
            return !reportTime.isBefore(fromHour) && reportTime.isBefore(toHour);
        }
        return !reportTime.isBefore(fromHour) || reportTime.isBefore(toHour);
    }

    private List<Long> resolveMillIdsForShootingReport(List<Long> userIDS) {
        if (userIDS != null && !userIDS.isEmpty()) {
            return userIDS;
        }
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

}
