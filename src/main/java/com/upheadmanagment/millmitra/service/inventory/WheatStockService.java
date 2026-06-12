/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.inventory.*;
import com.upheadmanagment.millmitra.dto.request_response.production.ReprocessingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.inventory.MonthlyWheatMoisture;
import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import com.upheadmanagment.millmitra.entity.inventory.WheatProductionConsumption;
import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import com.upheadmanagment.millmitra.entity.production.Reprocessing;
import com.upheadmanagment.millmitra.repository.inventory.MonthlyWheatMoistureRepo;
import com.upheadmanagment.millmitra.repository.inventory.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.inventory.WheatProductionConsumptionRepo;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import com.upheadmanagment.millmitra.repository.inward.UnloadingReportRepo;
import com.upheadmanagment.millmitra.repository.production.*;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WheatStockService extends BaseService {

    @Autowired
    private WheatStockRepo wheatStockRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StockStatementRepo stockStatementRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ReprocessingRepo reprocessingRepo;
    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private WheatProductionConsumptionRepo wheatProductionConsumptionRepo;
    @Autowired
    private MonthlyWheatMoistureRepo monthlyWheatMoistureRepo;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private TotalShiftReportRepo totalShiftReportRepo;
    @Autowired
    private SmallPackingTotalShiftReportRepo smallPackingTotalShiftReportRepo;
    @Lazy
    @Autowired
    private SalesSaudaHelper salesSaudaHelper;
    @Autowired
    private ShiftReportRepo shiftReportRepo;
    @Autowired
    private SmallPackingShiftReportRepo smallPackingShiftReportRepo;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            // Include auto-production consumption so the returned opening is accurate
            return computeClosingForEntity(wheatStockEntity.get(0));
        }
    }

    /**
     * Adds to for the calendar day of {@code receivedAt}.
     * <p>
     * This is used by inward flows to attribute received wheat to a specific
     * business date
     * (e.g. weighment time vs payment-complete time), while keeping all daily stock
     * math
     * consistent (opening = previous day's true closing).
     */
    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void addReceivedForDate(LocalDateTime receivedAt, BigDecimal deltaKg) {
        if (receivedAt == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0)
            return;

        LocalDate date = receivedAt.toLocalDate();
        LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(date);
        LocalDateTime dayEnd = date.atTime(23, 59, 59);

        try {
            List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart,
                    dayEnd);
            WheatStockEntity entity;
            log.info("WheatStockService.addReceivedForDate: date={}, deltaKg={}, matching entries found: {}", date,
                    deltaKg, dayEntries.size());

            if (dayEntries.isEmpty()) {
                BigDecimal opening = computeClosingBeforeDate(dayStart);
                entity = WheatStockEntity.builder()
                        .opening(opening)
                        .received(deltaKg)
                        .consumed(BigDecimal.ZERO)
                        .adjustment(BigDecimal.ZERO)
                        .build();
                entity.assignBusinessDate(dayStart);
                log.info(
                        "WheatStockService.addReceivedForDate: creating new entity for date {} with opening={}, received={}",
                        date, opening, deltaKg);
            } else {
                entity = dayEntries.get(0);
                BigDecimal currentReceived = Objects.requireNonNullElse(entity.getReceived(), BigDecimal.ZERO);
                entity.setReceived(currentReceived.add(deltaKg));
                log.info(
                        "WheatStockService.addReceivedForDate: updating existing entity (id={}) for date {} from received={} to {}",
                        entity.getId(), date, currentReceived, entity.getReceived());
            }

            WheatStockEntity savedEntity = wheatStockRepo.saveAndFlush(entity);
            forceBusinessDateIfNeeded(savedEntity, dayStart, dayEnd);
            log.info(
                    "WheatStockService.addReceivedForDate: entity saved successfully with id={}, received={}, createdAt={}, associatedMillIds={}",
                    savedEntity.getId(), savedEntity.getReceived(), savedEntity.getCreatedAt(),
                    savedEntity.getAssociatedMillIds());

            // Verify record was actually persisted by querying back
            List<WheatStockEntity> verifyEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart,
                    dayEnd);
            if (verifyEntries.isEmpty()) {
                log.error(
                        "WheatStockService.addReceivedForDate: CRITICAL - Entity was saved but cannot be retrieved! date={}, savedId={}",
                        date, savedEntity.getId());
            } else {
                log.debug(
                        "WheatStockService.addReceivedForDate: Verification successful - found {} entries for date {}",
                        verifyEntries.size(), date);
            }

            try {
                recascadeOpeningFromDate(receivedAt.toLocalDate());
            } catch (Exception recascadeException) {
                log.error(
                        "WheatStockService.addReceivedForDate: recascade failed after persisting received stock for date={}",
                        date, recascadeException);
            }
        } catch (Exception e) {
            log.error("WheatStockService.addReceivedForDate: Error while processing date={}, deltaKg={}", date, deltaKg,
                    e);
            throw e;
        }
    }

    /**
     * Adds to for the calendar day of {@code consumedAt}.
     * <p>
     * This is used by inbounding flows to track consumed wheat when final weight is
     * updated,
     * ensuring the wheat stock summary reflects actual consumption.
     *
     * @param consumedAt the datetime marking when wheat consumption occurred
     * @param deltaKg    the amount of wheat consumed in kg (positive value)
     */
    /**
     * Replaces the {@code received} amount for a calendar day (used when rebuilding from inbound data).
     */
    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void setReceivedForDate(LocalDate date, BigDecimal receivedKg) {
        if (date == null) {
            return;
        }
        BigDecimal targetReceived = Objects.requireNonNullElse(receivedKg, BigDecimal.ZERO);
        LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(date);
        LocalDateTime dayEnd = date.atTime(23, 59, 59);

        List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);
        WheatStockEntity entity;
        if (dayEntries.isEmpty()) {
            if (targetReceived.compareTo(BigDecimal.ZERO) == 0) {
                return;
            }
            entity = WheatStockEntity.builder()
                    .opening(computeClosingBeforeDate(dayStart))
                    .received(targetReceived)
                    .consumed(BigDecimal.ZERO)
                    .adjustment(BigDecimal.ZERO)
                    .build();
            entity.assignBusinessDate(dayStart);
        } else {
            entity = dayEntries.get(0);
            entity.setReceived(targetReceived);
        }

        WheatStockEntity savedEntity = wheatStockRepo.saveAndFlush(entity);
        forceBusinessDateIfNeeded(savedEntity, dayStart, dayEnd);
        try {
            recascadeOpeningFromDate(date);
        } catch (Exception recascadeException) {
            log.error("WheatStockService.setReceivedForDate: recascade failed for date={}", date, recascadeException);
        }
    }

    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void addConsumedForDate(LocalDateTime consumedAt, BigDecimal deltaKg) {
        if (consumedAt == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0)
            return;

        LocalDate date = consumedAt.toLocalDate();
        LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(date);
        LocalDateTime dayEnd = date.atTime(23, 59, 59);

        List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);
        WheatStockEntity entity;
        log.info("WheatStockService.addConsumedForDate: date={}, deltaKg={}, matching entries found: {}", date, deltaKg,
                dayEntries.size());
        if (dayEntries.isEmpty()) {
            BigDecimal opening = computeClosingBeforeDate(dayStart);
            entity = WheatStockEntity.builder()
                    .opening(opening)
                    .received(BigDecimal.ZERO)
                    .consumed(deltaKg)
                    .adjustment(BigDecimal.ZERO)
                    .build();
            entity.assignBusinessDate(dayStart);
            log.info("WheatStockService.addConsumedForDate: creating new entity for date {} with consumed={}", date,
                    deltaKg);
        } else {
            entity = dayEntries.get(0);
            BigDecimal currentConsumed = Objects.requireNonNullElse(entity.getConsumed(), BigDecimal.ZERO);
            entity.setConsumed(currentConsumed.add(deltaKg));
            log.info(
                    "WheatStockService.addConsumedForDate: updating existing entity (id={}) for date {} from consumed={} to {}",
                    entity.getId(), date, currentConsumed, entity.getConsumed());
        }
        WheatStockEntity savedEntity = wheatStockRepo.saveAndFlush(entity);
        forceBusinessDateIfNeeded(savedEntity, dayStart, dayEnd);
        log.info("WheatStockService.addConsumedForDate: entity saved successfully with id={}, consumed={}",
                savedEntity.getId(), savedEntity.getConsumed());
        try {
            recascadeOpeningFromDate(consumedAt.toLocalDate());
        } catch (Exception recascadeException) {
            log.error(
                    "WheatStockService.addConsumedForDate: recascade failed after persisting consumed stock for date={}",
                    date, recascadeException);
        }
    }

    // ==================== FEATURE 1 : Auto wheat consumption from production
    // ====================

    /**
     * Auto-deducts wheat consumed when production data is entered.
     * Called from
     * {@link com.upheadmanagment.millmitra.service.production.ProductionService}
     * after every successful production save.
     *
     * @param shiftId         the shift ID
     * @param consumptionDate the calendar date of the shift's start
     * @param deltaKg         additional wheat consumed (bags × bagWeight in kg)
     */
    @Transactional
    public void updateWheatConsumption(String shiftId, LocalDate consumptionDate, BigDecimal deltaKg) {
        if (shiftId == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0)
            return;
        WheatProductionConsumption consumption = wheatProductionConsumptionRepo.findByShiftIdAndDeletedFalse(shiftId)
                .orElse(WheatProductionConsumption.builder().shiftId(shiftId).consumptionDate(consumptionDate)
                        .consumedKg(BigDecimal.ZERO).build());
        consumption
                .setConsumedKg(Objects.requireNonNullElse(consumption.getConsumedKg(), BigDecimal.ZERO).add(deltaKg));
        wheatProductionConsumptionRepo.save(consumption);
    }

    /**
     * Reverses a previous production-based wheat deduction.
     * Called when a production entry is corrected / overwritten.
     *
     * @param shiftId the shift ID
     * @param deltaKg wheat amount to restore (bags × bagWeight in kg)
     */
    @Transactional
    public void reduceWheatConsumption(String shiftId, BigDecimal deltaKg) {
        if (shiftId == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0)
            return;
        wheatProductionConsumptionRepo.findByShiftIdAndDeletedFalse(shiftId).ifPresent(consumption -> {
            BigDecimal current = Objects.requireNonNullElse(consumption.getConsumedKg(), BigDecimal.ZERO);
            consumption.setConsumedKg(current.subtract(deltaKg));
            wheatProductionConsumptionRepo.save(consumption);
        });
    }

    // ==================== FEATURE 2 : Admin wheat stock adjustment
    // ====================

    /**
     * Admin: Add or update the manual wheat stock adjustment for a specific date.
     * If a {@link WheatStockEntity} already exists for that date it is updated;
     * otherwise a new record is created whose opening equals the previous day's
     * true closing (opening + received − consumed − productionConsumed +
     * adjustment).
     * <p>
     * Cross-date shifts are handled correctly: {@code computeClosingBeforeDate}
     * aggregates {@link WheatProductionConsumption} keyed by shift-start date,
     * so a night-shift that started on Day 1 but was entered on Day 2 morning
     * is still counted in Day 1's closing.
     *
     * @param date       the date of the adjustment (time component is ignored)
     * @param adjustment adjustment amount in kg (positive = add, negative = reduce)
     * @param remarks    optional reason (logged only; no notes field on entity yet)
     * @return updated {@link WheatStockEntityDTO}
     */
    @Transactional
    public WheatStockEntityDTO addWheatAdjustment(LocalDateTime date, BigDecimal adjustment, String remarks)
            throws JsonProcessingException {
        LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(date);
        LocalDateTime dayEnd = date.toLocalDate().atTime(23, 59, 59);

        List<WheatStockEntity> entities = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);
        WheatStockEntity entity;
        if (entities.isEmpty()) {
            // No record for this date – create one whose opening = previous day's true
            // closing
            // (includes production consumption so cross-date shifts are accounted for)
            BigDecimal prevClosing = computeClosingBeforeDate(dayStart);
            entity = WheatStockEntity.builder().opening(prevClosing).received(BigDecimal.ZERO).consumed(BigDecimal.ZERO)
                    .adjustment(adjustment).build();
            entity.assignBusinessDate(dayStart);
            log.info(
                    "WheatStockAdjustment: creating new WheatStockEntity for {} with adjustment={}; opening(prev closing)={}",
                    date.toLocalDate(), adjustment, prevClosing);
        } else {
            // Record already exists for today – just update the adjustment value
            entity = entities.get(0);
            entity.setAdjustment(adjustment);
            log.info("WheatStockAdjustment: updating existing WheatStockEntity id={} with adjustment={}",
                    entity.getId(), adjustment);
        }
        entity = wheatStockRepo.save(entity);
        forceBusinessDateIfNeeded(entity, dayStart, dayEnd);
        recascadeOpeningFromDate(date.toLocalDate());
        return buildWheatStockEntityDTOWithProduction(entity, date.toLocalDate());
    }

    /**
     * Admin: Update the adjustment field of an existing wheat stock record by its
     * ID.
     * Only the {@code adjustment} field is changed; opening, received and consumed
     * remain intact.
     *
     * @param id         the ID of the {@link WheatStockEntity} to update
     * @param adjustment new adjustment amount in kg (positive = add, negative =
     *                   reduce)
     * @param remarks    optional reason (logged only)
     * @return updated {@link WheatStockEntityDTO}
     */
    @Transactional
    public WheatStockEntityDTO updateWheatAdjustment(Long id, BigDecimal adjustment, String remarks) {
        WheatStockEntity entity = wheatStockRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Wheat stock record not found with id: " + id));
        entity.setAdjustment(adjustment);
        entity = wheatStockRepo.save(entity);
        log.info("WheatStockAdjustment: PUT update for id={} with adjustment={}; remarks={}", id, adjustment, remarks);
        recascadeOpeningFromDate(entity.getCreatedAt().toLocalDate());
        return buildWheatStockEntityDTOWithProduction(entity, entity.getCreatedAt().toLocalDate());
    }

    // ==================== FEATURE 3 : Monthly wheat stock summary with moisture
    // ====================

    /**
     * Computes the monthly wheat stock summary for a given year and month.
     * Aggregates daily WheatStockEntity records + auto-production consumption,
     * applies admin-input moisture deduction.
     *
     * @param year  calendar year (e.g. 2026)
     * @param month calendar month 1–12
     * @return {@link MonthlyWheatStockSummaryDTO}
     */
    public MonthlyWheatStockSummaryDTO getMonthlyWheatStockSummary(int year, int month) {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        // Opening = closing of the day before the month starts
        BigDecimal openingStock = computeClosingBeforeDate(startDate.atStartOfDay());

        // Aggregate daily records within the month
        List<WheatStockEntity> monthEntries = wheatStockRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(startDate.atStartOfDay(), endDate.atTime(23, 59, 59));

        BigDecimal received = monthEntries.stream()
                .map(e -> Objects.requireNonNullElse(e.getReceived(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal manualConsumed = monthEntries.stream()
                .map(e -> Objects.requireNonNullElse(e.getConsumed(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal adjustment = monthEntries.stream()
                .map(e -> Objects.requireNonNullElse(e.getAdjustment(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Production-based consumption computed directly from production tables
        BigDecimal productionConsumed = computeProductionConsumedFromTables(startDate, endDate);

        BigDecimal totalConsumed = manualConsumed.add(productionConsumed);

        // Moisture
        MonthlyWheatMoisture moistureEntry = monthlyWheatMoistureRepo.findByYearAndMonthAndDeletedFalse(year, month)
                .orElse(null);
        BigDecimal moisturePercentage = (moistureEntry != null && moistureEntry.getMoisturePercentage() != null)
                ? moistureEntry.getMoisturePercentage()
                : BigDecimal.ZERO;

        BigDecimal closingBeforeMoisture = openingStock.add(received).subtract(totalConsumed).add(adjustment);

        BigDecimal moistureDeductionKg = closingBeforeMoisture.compareTo(BigDecimal.ZERO) > 0
                ? closingBeforeMoisture.multiply(moisturePercentage).divide(BigDecimal.valueOf(100), 2,
                        RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal moistureDeduction = moistureDeductionKg.negate();
        BigDecimal closingStock = openingStock.add(received).subtract(totalConsumed).add(adjustment)
                .add(moistureDeduction);

        return MonthlyWheatStockSummaryDTO.builder().year(year).month(month)
                .monthName(startDate.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .openingStock(openingStock).received(received).manualConsumed(manualConsumed)
                .productionConsumed(productionConsumed).totalConsumed(totalConsumed).adjustment(adjustment)
                .moisturePercentage(moisturePercentage).moistureDeductionKg(moistureDeductionKg)
                .closingStock(closingStock).build();
    }

    /**
     * Admin: Save or update moisture percentage for a specific month.
     *
     * @param year               calendar year
     * @param month              calendar month 1–12
     * @param moisturePercentage percentage e.g. 2.50
     * @param notes              optional note
     * @return saved {@link MonthlyWheatMoisture}
     */
    @Transactional
    public MonthlyWheatMoisture saveMoisture(int year, int month, BigDecimal moisturePercentage, String notes) {
        MonthlyWheatMoisture moisture = monthlyWheatMoistureRepo.findByYearAndMonthAndDeletedFalse(year, month)
                .orElse(MonthlyWheatMoisture.builder().year(year).month(month).build());
        moisture.setMoisturePercentage(moisturePercentage);
        moisture.setNotes(notes);
        return monthlyWheatMoistureRepo.save(moisture);
    }

    // ==================== EXISTING METHODS (updated to include production
    // consumption & adjustment) ====================

    /**
     * Retrieves a summary of wheat stock for the specified date and mills.
     */
    public WheatStockSummeryDTO getWheatStockSummery(LocalDateTime requestDate, List<Long> millIds)
            throws JsonProcessingException {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<UnloadingReport> unloadingReports;
        if (Objects.isNull(millIds)) {
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate,
                    requestDate.withHour(23).withMinute(59).withSecond(59));
        } else {
            String millJson = objectMapper.writeValueAsString(millIds);
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
                    requestDate, requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        }
        Long hessianBag = collectAllHessianBag(unloadingReports);
        Long plasticBag = collectAllPlasticBag(unloadingReports);
        return WheatStockSummeryDTO.builder().wheatStock(getWheatStock(requestDate, millIds))
                .productStocks(getStockStatement(requestDate, millIds))
                .reprocessing(getReprocessing(requestDate, millIds)).hessianBag(hessianBag).hdpeBag(plasticBag).build();
    }

    /**
     * Retrieves a per-day wheat stock summary list across a date range.
     * <p>
     * <ul>
     * <li><b>wheatStock</b> – one {@link WheatStockEntityDTO} per calendar day in
     * [fromDate, toDate].
     * Each day's opening equals the true closing of the previous day;
     * received / consumed / adjustment come from that day's
     * {@link WheatStockEntity} (zero if absent);
     * productionConsumed is computed from production tables for that day;
     * closing = opening + received − consumed − productionConsumed +
     * adjustment.</li>
     * <li><b>productStocks</b> – one merged stock entry per product per day in the
     * range (missing days carry forward closing stock).</li>
     * <li><b>reprocessing</b> – all reprocessing records created within the
     * range.</li>
     * <li><b>hessianBag / hdpeBag</b> – daily bag stock lists with carry-forward
     * closing. Hessian receive = shipment packets ({@link Shipment#getBags()}) minus
     * plastic bags ({@link UnloadingReport#getPlasticBags()}); HDPE receive = plastic bags only.</li>
     * </ul>
     *
     * @param fromDate start date (inclusive); defaults to today when null
     * @param toDate   end date (inclusive); defaults to {@code fromDate} when null
     * @return {@link WheatStockRangeSummaryDTO}
     */
    public WheatStockRangeSummaryDTO getWheatStockSummeryByDateRange(LocalDate fromDate, LocalDate toDate)
            throws JsonProcessingException {
        if (fromDate == null)
            fromDate = LocalDate.now();
        if (toDate == null)
            toDate = fromDate;

        LocalDateTime rangeStart = fromDate.atStartOfDay();
        LocalDateTime rangeEnd = toDate.atTime(LocalTime.MAX);

        // Build per-day wheat stock entries
        // Running opening starts as the true closing just before fromDate
        BigDecimal runningOpening = computeClosingBeforeDate(rangeStart);

        List<WheatStockEntityDTO> wheatStockList = new ArrayList<>();
        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.atTime(LocalTime.MAX);

            List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart,
                    dayEnd);

            BigDecimal received, manualConsumed, adjustment;
            Long entityId = null;
            LocalDateTime entityCreatedAt = null;
            if (!dayEntries.isEmpty()) {
                WheatStockEntity ws = dayEntries.get(0);
                received = Objects.requireNonNullElse(ws.getReceived(), BigDecimal.ZERO);
                manualConsumed = Objects.requireNonNullElse(ws.getConsumed(), BigDecimal.ZERO);
                adjustment = Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO);
                entityId = ws.getId();
                entityCreatedAt = ws.getCreatedAt();
            } else {
                received = BigDecimal.ZERO;
                manualConsumed = BigDecimal.ZERO;
                adjustment = BigDecimal.ZERO;
            }

            BigDecimal productionConsumed = computeProductionConsumedFromTables(cursor, cursor);
            BigDecimal total = runningOpening.add(received);
            BigDecimal closing = total.subtract(manualConsumed).subtract(productionConsumed).add(adjustment);

            WheatStockEntityDTO dayDTO = WheatStockEntityDTO.builder().opening(runningOpening).received(received)
                    .consumed(manualConsumed).adjustment(adjustment).productionConsumed(productionConsumed).total(total)
                    .closing(closing).build();
            // Propagate DB identity fields when a persisted record exists for this day
            if (entityId != null)
                dayDTO.setId(entityId);
            // Always set createdAt to the date this stock entry represents
            dayDTO.setCreatedAt(cursor.atStartOfDay());
            wheatStockList.add(dayDTO);

            // Next day's opening = this day's closing
            runningOpening = closing;
            cursor = cursor.plusDays(1);
        }

        // Unloading reports – include day before range for bag carry-forward opening
        List<UnloadingReport> unloadingReports = unloadingReportRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(fromDate.minusDays(1).atStartOfDay(), rangeEnd);

        // Reprocessing – all records within range
        List<ReprocessingDTO> reprocessingList = reprocessingRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd).stream().map(this::mapFromEntity)
                .toList();

        return WheatStockRangeSummaryDTO.builder().fromDate(fromDate).toDate(toDate).wheatStock(wheatStockList)
                .productStocks(getStockStatementByDateRange(fromDate, toDate)).reprocessing(reprocessingList)
                .hessianBag(buildBagStockByDateRange(unloadingReports, fromDate, toDate, true))
                .hdpeBag(buildBagStockByDateRange(unloadingReports, fromDate, toDate, false))
                .build();
    }

    /**
     * Retrieves a date-aware in-stock summary for the UI report, keeping the
     * existing production range summary intact.
     */
    public WheatStockRangeReportDTO getInStockSummaryByDateRange(LocalDate fromDate, LocalDate toDate)
            throws JsonProcessingException {

        if (fromDate == null) {
            fromDate = LocalDate.now();
        }

        if (toDate == null) {
            toDate = fromDate;
        }

        if (toDate.isBefore(fromDate)) {
            LocalDate swap = fromDate;
            fromDate = toDate;
            toDate = swap;
        }

        LocalDateTime rangeStart = fromDate.atStartOfDay();
        LocalDateTime rangeEnd = toDate.atTime(LocalTime.MAX);

        BigDecimal runningOpening = computeClosingBeforeDate(rangeStart);

        List<WheatStockRangeDayDTO> wheatStockList = new ArrayList<>();

        LocalDate cursor = fromDate;

        while (!cursor.isAfter(toDate)) {

            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.atTime(LocalTime.MAX);

            List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart,
                    dayEnd);

            BigDecimal received = BigDecimal.ZERO;
            BigDecimal manualConsumed = BigDecimal.ZERO;
            BigDecimal adjustment = BigDecimal.ZERO;

            Long entityId = null;

            if (!dayEntries.isEmpty()) {

                WheatStockEntity ws = dayEntries.get(0);

                received = Objects.requireNonNullElse(ws.getReceived(), BigDecimal.ZERO);

                manualConsumed = Objects.requireNonNullElse(ws.getConsumed(), BigDecimal.ZERO);

                adjustment = Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO);

                entityId = ws.getId();
            }

            // Auto production consumption
            BigDecimal productionConsumed = computeProductionConsumedFromTables(cursor, cursor);

            // Final consumed visible in API
            BigDecimal totalConsumed = manualConsumed.add(productionConsumed);

            // Total stock before deduction
            BigDecimal total = runningOpening.add(received);

            // Final closing stock
            BigDecimal closing = total.subtract(totalConsumed).add(adjustment);

            wheatStockList.add(WheatStockRangeDayDTO.builder().id(entityId).date(cursor)

                    .opening(runningOpening)

                    .received(received)

                    // Consumed (manual only, to prevent double deduction in UI)
                    .consumed(manualConsumed)

                    // Separate production consumption
                    .productionConsumed(productionConsumed)

                    .total(total)

                    .adjustment(adjustment)

                    .closing(closing)

                    .build());

            // Next day's opening
            runningOpening = closing;

            cursor = cursor.plusDays(1);
        }

        List<WheatStockRangeProductDTO> productStocks = buildInStockProductStocksByDateRange(fromDate, toDate);

        List<UnloadingReport> unloadingReports = unloadingReportRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd);

        return WheatStockRangeReportDTO.builder().fromDate(fromDate).toDate(toDate)

                .wheatStock(wheatStockList)

                .productStocks(productStocks)

                .reprocessing(reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd).stream()
                        .map(this::mapFromEntity).toList())

                .hessianBag(collectAllHessianBag(unloadingReports))

                .hdpeBag(collectAllPlasticBag(unloadingReports))

                .build();
    }

    /**
     * Creates or updates a reprocessing entry based on the provided DTO.
     */
    public ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findByShiftIdAndDeletedFalse(reprocessingDTO.getShiftId())
                .orElse(modelMapper.map(reprocessingDTO, Reprocessing.class));
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    /**
     * Retrieves the wheat stock for the specified date and mills.
     * Now includes auto-calculated productionConsumed and admin adjustment in the
     * closing balance.
     */
    public WheatStockEntityDTO getWheatStock(LocalDateTime requestDate, List<Long> millIds)
            throws JsonProcessingException {
        List<WheatStockEntity> wheatStockEntity;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalseAndMillIdIn(
                    requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59),
                    millJson);
        } else {
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                    requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59));
        }

        // Fetch auto-calculated production consumption for the day directly from
        // production tables
        BigDecimal productionConsumed = computeProductionConsumedFromTables(requestDate.toLocalDate(),
                requestDate.toLocalDate());

        WheatStockEntityDTO wheatStockEntityDTO;
        if (wheatStockEntity.isEmpty()) {
            BigDecimal opening = computeClosingBeforeDate(requestDate.toLocalDate().atStartOfDay());
            BigDecimal total = opening;
            BigDecimal closing = total.subtract(productionConsumed);

            WheatStockEntityDTO dto = WheatStockEntityDTO.builder().opening(opening).received(BigDecimal.ZERO)
                    .consumed(BigDecimal.ZERO).adjustment(BigDecimal.ZERO).productionConsumed(productionConsumed)
                    .total(total).closing(closing).build();
            dto.setCreatedAt(requestDate.toLocalDate().atStartOfDay());
            return dto;
        } else {
            WheatStockEntity ws = wheatStockEntity.get(0);
            wheatStockEntityDTO = modelMapper.map(ws, WheatStockEntityDTO.class);
            wheatStockEntityDTO.setTotal(Objects.requireNonNullElse(wheatStockEntityDTO.getOpening(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(wheatStockEntityDTO.getReceived(), BigDecimal.ZERO)));
            wheatStockEntityDTO.setProductionConsumed(productionConsumed);
            wheatStockEntityDTO.setAdjustment(Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO));
            // closing = total - manualConsumed - productionConsumed + adjustment
            wheatStockEntityDTO.setClosing(wheatStockEntityDTO.getTotal()
                    .subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))
                    .subtract(productionConsumed)
                    .add(Objects.requireNonNullElse(wheatStockEntityDTO.getAdjustment(), BigDecimal.ZERO)));
        }
        return wheatStockEntityDTO;
    }

    /**
     * Retrieves the stock statement for the specified date and mills.
     */
    private List<StockStatementDTO> getStockStatement(LocalDateTime requestDate, List<Long> millIds) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<ProductBagMappingDTO> productBagMappingDTO = productBagMappingRepo.findAllByDeletedFalse().stream()
                .map(super::mapFromProductBagMapping).toList();
        Map<Long, StockStatement> latestStockMap = stockStatementRepo
                .findLatestStockStatementsForAllProductsByDate(requestDate.withHour(23).withMinute(59).withSecond(59))
                .stream()
                .collect(Collectors.toMap(StockStatement::getProductBagMappingId, stockStatement -> stockStatement));
        LocalDateTime finalRequestDate = requestDate;
        return productBagMappingDTO.stream().map(productBagMapping -> {
            Optional<StockStatement> optional = latestStockMap.containsKey(productBagMapping.getId())
                    ? Optional.ofNullable(latestStockMap.get(productBagMapping.getId()))
                    : Optional.empty();

            AtomicReference<StockStatementDTO> stockStatementDTO = new AtomicReference<>(StockStatementDTO.builder()
                    .opening(BigDecimal.ZERO).production(BigDecimal.ZERO).repackagingIn(BigDecimal.ZERO)
                    .adjustment(BigDecimal.ZERO).dispatch(BigDecimal.ZERO).build());

            stockStatementDTO.get().setProductBagMappingId(productBagMapping.getId());
            stockStatementDTO.get().setProductBagMapping(productBagMapping);

            optional.ifPresent(stockStatement -> {
                if (stockStatement.getCreatedAt().toLocalDate().equals(finalRequestDate.toLocalDate())) {
                    stockStatementDTO.set(modelMapper.map(stockStatement, StockStatementDTO.class));
                    // Restore productBagMapping – modelMapper does not populate it from the entity,
                    // so we re-set it from the already-fetched DTO to ensure it is never null.
                    stockStatementDTO.get().setProductBagMapping(productBagMapping);
                } else {
                    BigDecimal openingStock = Objects.requireNonNullElse(stockStatement.getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(stockStatement.getProduction(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(stockStatement.getRepackagingIn(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(stockStatement.getDispatch(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(stockStatement.getAdjustment(), BigDecimal.ZERO));
                    stockStatementDTO.get().setOpening(openingStock);
                }
            });

            stockStatementDTO.get().setClosing(Objects
                    .requireNonNullElse(stockStatementDTO.get().getOpening(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getProduction(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getRepackagingIn(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(stockStatementDTO.get().getDispatch(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getAdjustment(), BigDecimal.ZERO)));
            stockStatementDTO.get().setProductName(productBagMapping.getProductSKU());
            stockStatementDTO.get().setProductSKU(productBagMapping.getProductSKU());
            return stockStatementDTO.get();
        }).toList();
    }

    /**
     * Retrieves date-range filtered stock statements grouped by product with one merged
     * entry per calendar day (opening = first record, closing = last, movements summed).
     * Missing days carry forward the previous closing stock.
     */
    private List<ProductStockRangeDTO> getStockStatementByDateRange(LocalDate fromDate, LocalDate toDate) {
        LocalDate safeFromDate = Objects.requireNonNullElse(fromDate, LocalDate.now());
        LocalDate safeToDate = Objects.requireNonNullElse(toDate, safeFromDate);
        // Look back to the day before fromDate, but never less than 7 days so single-day
        // queries see the same prior statements as a multi-day range starting earlier.
        LocalDate fetchFromDate = safeFromDate.minusDays(1);
        LocalDate minLookBack = safeToDate.minusDays(7);
        if (minLookBack.isBefore(fetchFromDate)) {
            fetchFromDate = minLookBack;
        }
        LocalDateTime fetchStart = fetchFromDate.atStartOfDay();
        LocalDateTime rangeEnd = safeToDate.atTime(LocalTime.MAX);

        Map<Long, ProductBagMappingDTO> productById = productBagMappingRepo.findAllByDeletedFalse().stream()
                .map(super::mapFromProductBagMapping)
                .collect(Collectors.toMap(ProductBagMappingDTO::getId, product -> product, (a, b) -> a));

        Map<Long, List<StockStatement>> statementsByProduct = stockStatementRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(fetchStart, rangeEnd).stream()
                .collect(Collectors.groupingBy(StockStatement::getProductBagMappingId));

        return statementsByProduct.entrySet().stream()
                .map(entry -> {
                    ProductBagMappingDTO product = productById.get(entry.getKey());
                    if (product == null) {
                        return null;
                    }

                    Map<LocalDate, List<StockStatement>> byDate = entry.getValue().stream()
                            .collect(Collectors.groupingBy(s -> s.getCreatedAt().toLocalDate()));

                    Map<LocalDate, StockStatementDTO> recordsByDate = new HashMap<>();
                    byDate.forEach((date, dayStatements) ->
                            recordsByDate.put(date, mergeStockStatementsForDay(dayStatements, product)));

                    List<StockStatementDTO> dailyStock = fillProductStockGaps(
                            recordsByDate, safeFromDate, safeToDate, entry.getKey(), product);

                    return ProductStockRangeDTO.builder()
                            .productBagMapping(product)
                            .stock(dailyStock)
                            .build();
                })
                .filter(Objects::nonNull)
                .filter(productStock -> !productStock.getStock().isEmpty())
                .toList();
    }

    private StockStatementDTO mergeStockStatementsForDay(List<StockStatement> dayStatements,
            ProductBagMappingDTO product) {
        List<StockStatement> sorted = dayStatements.stream()
                .sorted(Comparator.comparing(StockStatement::getCreatedAt))
                .toList();
        StockStatement first = sorted.get(0);
        StockStatement last = sorted.get(sorted.size() - 1);
        LocalDate date = first.getCreatedAt().toLocalDate();

        BigDecimal production = sumBigDecimal(sorted, StockStatement::getProduction);
        BigDecimal repackagingIn = sumBigDecimal(sorted, StockStatement::getRepackagingIn);
        BigDecimal dispatch = sumBigDecimal(sorted, StockStatement::getDispatch);
        BigDecimal adjustment = sumBigDecimal(sorted, StockStatement::getAdjustment);

        BigDecimal opening = first.getOpening();
        BigDecimal closing = last.getClosing() != null
                ? last.getClosing()
                : computeStockStatementClosing(opening, production, repackagingIn, dispatch, adjustment);

        StockStatementDTO dto = new StockStatementDTO();
        dto.setCreatedAt(date.atStartOfDay());
        dto.setUpdatedAt(date.plusDays(1).atStartOfDay());
        dto.setProductBagMappingId(product.getId());
        dto.setProductName(product.getProductSKU());
        dto.setProductSKU(product.getProductSKU());
        dto.setOpening(opening);
        dto.setProduction(production);
        dto.setRepackagingIn(repackagingIn);
        dto.setDispatch(dispatch);
        dto.setAdjustment(adjustment);
        dto.setClosing(closing);
        return dto;
    }

    private List<StockStatementDTO> fillProductStockGaps(
            Map<LocalDate, StockStatementDTO> recordsByDate,
            LocalDate fromDate,
            LocalDate toDate,
            Long productBagMappingId,
            ProductBagMappingDTO product
    ) {
        List<StockStatementDTO> result = new ArrayList<>();
        BigDecimal previousClosing = resolveProductClosingBeforeDate(productBagMappingId, fromDate, recordsByDate);

        for (LocalDate current = fromDate; !current.isAfter(toDate); current = current.plusDays(1)) {
            StockStatementDTO entry = recordsByDate.get(current);
            if (entry == null || isCarryForwardOnly(entry)) {
                StockStatementDTO loaded = loadMergedStockForDay(productBagMappingId, current, product);
                if (loaded != null) {
                    entry = loaded;
                }
            }
            if (entry != null) {
                result.add(entry);
                previousClosing = entry.getClosing();
            } else {
                result.add(buildCarriedForwardStockStatement(current, previousClosing, product));
            }
        }
        return result;
    }

    /**
     * Loads and merges all {@link StockStatement} rows for a product on a calendar day.
     * Used when the in-memory range map missed same-day movements (e.g. single-day queries).
     */
    private StockStatementDTO loadMergedStockForDay(
            Long productBagMappingId,
            LocalDate date,
            ProductBagMappingDTO product
    ) {
        List<StockStatement> dayStatements = stockStatementRepo
                .findAllByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                        productBagMappingId,
                        date.atStartOfDay(),
                        date.atTime(LocalTime.MAX));
        if (dayStatements.isEmpty()) {
            return null;
        }
        return mergeStockStatementsForDay(dayStatements, product);
    }

    private boolean isCarryForwardOnly(StockStatementDTO entry) {
        if (entry.getOpening() == null || entry.getClosing() == null) {
            return false;
        }
        if (entry.getOpening().compareTo(entry.getClosing()) != 0) {
            return false;
        }
        return isZeroOrNull(entry.getProduction())
                && isZeroOrNull(entry.getRepackagingIn())
                && isZeroOrNull(entry.getDispatch())
                && isZeroOrNull(entry.getAdjustment());
    }

    private boolean isZeroOrNull(BigDecimal value) {
        return value == null || value.compareTo(BigDecimal.ZERO) == 0;
    }

    private StockStatementDTO buildCarriedForwardStockStatement(
            LocalDate date,
            BigDecimal closingStock,
            ProductBagMappingDTO product
    ) {
        StockStatementDTO dto = new StockStatementDTO();
        dto.setCreatedAt(date.atStartOfDay());
        dto.setUpdatedAt(date.atStartOfDay());
        dto.setProductBagMappingId(product.getId());
        dto.setProductName(product.getProductSKU());
        dto.setProductSKU(product.getProductSKU());
        dto.setOpening(closingStock);
        dto.setProduction(BigDecimal.ZERO);
        dto.setRepackagingIn(BigDecimal.ZERO);
        dto.setDispatch(BigDecimal.ZERO);
        dto.setAdjustment(BigDecimal.ZERO);
        dto.setClosing(closingStock);
        return dto;
    }

    private BigDecimal resolveProductClosingBeforeDate(
            Long productBagMappingId,
            LocalDate beforeDate,
            Map<LocalDate, StockStatementDTO> recordsByDate
    ) {
        StockStatementDTO previousDayEntry = recordsByDate.get(beforeDate.minusDays(1));
        if (previousDayEntry != null && previousDayEntry.getClosing() != null) {
            return previousDayEntry.getClosing();
        }

        Optional<LocalDate> latestPriorDate = recordsByDate.keySet().stream()
                .filter(date -> date.isBefore(beforeDate))
                .max(Comparator.naturalOrder());
        if (latestPriorDate.isPresent() && recordsByDate.get(latestPriorDate.get()).getClosing() != null) {
            return recordsByDate.get(latestPriorDate.get()).getClosing();
        }

        return stockStatementRepo
                .findTop1ByProductBagMappingIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(
                        productBagMappingId, beforeDate.atStartOfDay())
                .map(StockStatement::getClosing)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal computeStockStatementClosing(
            BigDecimal opening,
            BigDecimal production,
            BigDecimal repackagingIn,
            BigDecimal dispatch,
            BigDecimal adjustment
    ) {
        return Objects.requireNonNullElse(opening, BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(production, BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(repackagingIn, BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(dispatch, BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(adjustment, BigDecimal.ZERO));
    }

    private BigDecimal sumBigDecimal(List<StockStatement> statements,
            java.util.function.Function<StockStatement, BigDecimal> getter) {
        return statements.stream()
                .map(getter)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Builds per-day bag totals from unloading reports with carry-forward closing stock.
     * Hessian: shipment packets minus plastic bags per report; HDPE: plastic bags only.
     */
    private List<BagStockRangeDayDTO> buildBagStockByDateRange(
            List<UnloadingReport> unloadingReports,
            LocalDate fromDate,
            LocalDate toDate,
            boolean hessian
    ) {
        Map<Long, Shipment> shipmentsById = loadShipmentsForReports(unloadingReports);

        Map<LocalDate, Long> receiveByDate = unloadingReports.stream()
                .collect(Collectors.groupingBy(
                        report -> report.getCreatedAt().toLocalDate(),
                        Collectors.summingLong(report -> hessian
                                ? sumHessianBags(report, shipmentsById)
                                : sumPlasticBags(report))
                ));

        long previousClosing = unloadingReports.stream()
                .filter(report -> report.getCreatedAt().toLocalDate().isBefore(fromDate))
                .mapToLong(report -> hessian
                        ? sumHessianBags(report, shipmentsById)
                        : sumPlasticBags(report))
                .sum();

        List<BagStockRangeDayDTO> result = new ArrayList<>();
        for (LocalDate current = fromDate; !current.isAfter(toDate); current = current.plusDays(1)) {
            long receive = receiveByDate.getOrDefault(current, 0L);
            long opening = previousClosing;
            long closing = opening + receive;
            result.add(BagStockRangeDayDTO.builder()
                    .date(current)
                    .opening(opening)
                    .receive(receive)
                    .closing(closing)
                    .build());
            previousClosing = closing;
        }
        return result;
    }

    private Map<Long, Shipment> loadShipmentsForReports(List<UnloadingReport> unloadingReports) {
        Set<Long> shipmentIds = unloadingReports.stream()
                .map(UnloadingReport::getShipmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (shipmentIds.isEmpty()) {
            return Map.of();
        }
        return shipmentRepo.findAllById(shipmentIds).stream()
                .collect(Collectors.toMap(Shipment::getId, shipment -> shipment, (a, b) -> a));
    }

    /** Shipment packet count from the linked  field. */
    private long sumShipmentPackets(UnloadingReport report, Map<Long, Shipment> shipmentsById) {
        if (report.getShipmentId() == null) {
            return 0L;
        }
        Shipment shipment = shipmentsById.get(report.getShipmentId());
        if (shipment == null || shipment.getBags() == null) {
            return 0L;
        }
        return shipment.getBags().longValue();
    }

    /**
     * Hessian (jute) bag receive = shipment packets − plastic bags on the same unloading report.
     */
    private long sumHessianBags(UnloadingReport report, Map<Long, Shipment> shipmentsById) {
        return sumShipmentPackets(report, shipmentsById) - sumPlasticBags(report);
    }

    private long sumPlasticBags(UnloadingReport report) {
        return report.getPlasticBags() == null ? 0L : report.getPlasticBags();
    }

    private List<WheatStockRangeProductDTO> buildInStockProductStocksByDateRange(LocalDate fromDate, LocalDate toDate) {
        LocalDate safeFromDate = Objects.requireNonNullElse(fromDate, LocalDate.now());
        LocalDate safeToDate = Objects.requireNonNullElse(toDate, safeFromDate);
        LocalDateTime rangeStart = safeFromDate.atStartOfDay();
        LocalDateTime rangeEnd = safeToDate.atTime(23, 59, 59);

        List<ProductBagMappingDTO> products = productBagMappingRepo.findAllByDeletedFalse().stream()
                .map(super::mapFromProductBagMapping).toList();

        Map<Long, List<WheatStockRangeProductRecordDTO>> stockByProduct = stockStatementRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd).stream()
                .map(entity -> WheatStockRangeProductRecordDTO.builder().id(entity.getId())
                        .date(entity.getCreatedAt() != null ? entity.getCreatedAt().toLocalDate() : null)
                        .productBagMappingId(entity.getProductBagMappingId()).opening(entity.getOpening())
                        .production(entity.getProduction()).repackagingIn(entity.getRepackagingIn())
                        .dispatch(entity.getDispatch()).adjustment(entity.getAdjustment()).closing(entity.getClosing())
                        .build())
                .peek(dto -> products.stream().filter(item -> item.getId().equals(dto.getProductBagMappingId()))
                        .findFirst().ifPresent(product -> {
                            dto.setProductName(product.getProductSKU());
                            dto.setProductSKU(product.getProductSKU());
                        }))
                .collect(Collectors.groupingBy(WheatStockRangeProductRecordDTO::getProductBagMappingId,
                        Collectors.collectingAndThen(Collectors.toList(),
                                list -> list.stream()
                                        .sorted(Comparator.comparing(WheatStockRangeProductRecordDTO::getDate,
                                                Comparator.nullsLast(Comparator.naturalOrder())))
                                        .toList())));

        return products.stream()
                .map(product -> WheatStockRangeProductDTO.builder().productBagMapping(product)
                        .stock(stockByProduct.getOrDefault(product.getId(), List.of())).build())
                .filter(productStock -> !productStock.getStock().isEmpty()).toList();
    }

    /**
     * Retrieves the reprocessing data for the specified date and mills.
     */
    public List<ReprocessingDTO> getReprocessing(LocalDateTime requestDate, List<Long> millIds)
            throws JsonProcessingException {
        List<Reprocessing> reprocessing;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
                    requestDate.withHour(0).withMinute(0).withSecond(0),
                    requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                    requestDate.withHour(0).withMinute(0).withSecond(0),
                    requestDate.withHour(23).withMinute(59).withSecond(59));
        }
        return reprocessing.stream().map(this::mapFromEntity).toList();
    }

    /**
     * Retrieves a reprocessing entry by its ID.
     */
    public ReprocessingDTO getReprocessingById(Long id) {
        Reprocessing reprocessing = reprocessingRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(
                massagesUtil.languageProcess("global.reprocessing.request.not.found", null)));
        return mapFromEntity(reprocessing);
    }

    /**
     * Updates an existing reprocessing entry based on the provided DTO.
     */
    public ReprocessingDTO updateReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findById(reprocessingDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.reprocessing.request.not.found", null)));
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    // ==================== PRIVATE HELPERS ====================

    /**
     * Recalculates and persists the {@code opening} field for every
     * {@link WheatStockEntity} whose date is strictly after {@code changedDate}.
     * <p>
     * Must be called after any mutation (received / consumed / adjustment) so that
     * the chain <em>closing(day N) = opening(day N+1)</em> stays consistent across
     * all existing daily records.
     * <p>
     * Formula for each day:
     * 
     * <pre>
     *   closing(day) = opening + received − consumed − productionConsumed + adjustment
     *   opening(day+1) = closing(day)
     * </pre>
     *
     * @param changedDate the date whose record was just mutated; all records
     *                    <em>after</em> this date are recascaded.
     */
    @Transactional
    protected void recascadeOpeningFromDate(LocalDate changedDate) {
        // Seed: true closing of the changed day (includes production from tables)
        BigDecimal runningClosing = computeClosingBeforeDate(changedDate.plusDays(1).atStartOfDay());

        // All subsequent persisted records, oldest first
        List<WheatStockEntity> subsequentRecords = wheatStockRepo
                .findAllByCreatedAtAfterAndDeletedFalseOrderByCreatedAtAsc(
                        changedDate.atTime(23, 59, 59));

        if (subsequentRecords.isEmpty())
            return;

        List<WheatStockEntity> toSave = new ArrayList<>();
        for (WheatStockEntity ws : subsequentRecords) {
            LocalDate wsDate = ws.getCreatedAt().toLocalDate();
            ws.setOpening(runningClosing);
            // Recompute this day's closing to seed the next iteration
            BigDecimal prodConsumed = computeProductionConsumedFromTables(wsDate, wsDate);
            runningClosing = runningClosing
                    .add(Objects.requireNonNullElse(ws.getReceived(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(ws.getConsumed(), BigDecimal.ZERO))
                    .subtract(prodConsumed)
                    .add(Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO));
            toSave.add(ws);
        }

        wheatStockRepo.saveAll(toSave);
        log.info("recascadeOpeningFromDate: updated opening for {} records after date {}", toSave.size(), changedDate);
    }

    /**
     * Computes the total wheat consumed (in kg) from actual production tables
     * for all shifts whose startTime falls within [from, to] (inclusive,
     * date-only).
     * <p>
     * Queries both
     * {@link com.upheadmanagment.millmitra.entity.production.TotalShiftReport}
     * (regular products) and
     * {@link com.upheadmanagment.millmitra.entity.production.SmallPackingTotalShiftReport}
     * (internal-brand / small packing products) and converts quantities to kg using
     * {@link SalesSaudaHelper#getWeightInKg}.
     * <p>
     * This replaces {@link WheatProductionConsumptionRepo} reads so that the
     * summary is
     * always accurate even when the async {@code WheatProductionConsumption} cache
     * is not
     * yet populated (e.g. historical data or after a failed save).
     *
     * @param from start date (inclusive)
     * @param to   end date (inclusive)
     * @return total consumed in kg
     */
    private BigDecimal computeProductionConsumedFromTables(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(23, 59, 59);

        // BigDecimal regular =
        // totalShiftReportRepo.findAllByShiftIdInAndDeletedFalse(shiftIds).stream()
        BigDecimal regular = shiftReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null).map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null
                            ? BigDecimal.valueOf(e.getProduct().getBagWeight())
                            : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                }).reduce(BigDecimal.ZERO, BigDecimal::add);

        // BigDecimal smallPacking =
        // smallPackingTotalShiftReportRepo.findAllByShiftIdInAndDeletedFalse(shiftIds).stream()
        BigDecimal smallPacking = smallPackingShiftReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end)
                .stream().filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null).map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null
                            ? BigDecimal.valueOf(e.getProduct().getBagWeight())
                            : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                }).reduce(BigDecimal.ZERO, BigDecimal::add);

        return regular.add(smallPacking);
    }

    /**
     * Computes the true closing stock for a single {@link WheatStockEntity}.
     * <p>
     * Formula:
     * {@code opening + received − manualConsumed − productionConsumed + adjustment}
     * <p>
     * Production consumption is fetched from {@link WheatProductionConsumption}
     * keyed by
     * the entity's creation date. Because we store shift consumption on the shift's
     * <em>start</em> date, a night-shift that crosses midnight is still credited to
     * the
     * correct calendar day.
     *
     * @param ws the wheat-stock entity
     * @return true closing amount in kg
     */
    private BigDecimal computeClosingForEntity(WheatStockEntity ws) {
        LocalDate wsDate = ws.getCreatedAt().toLocalDate();
        BigDecimal productionConsumed = computeProductionConsumedFromTables(wsDate, wsDate);

        return Objects.requireNonNullElse(ws.getOpening(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(ws.getReceived(), BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(ws.getConsumed(), BigDecimal.ZERO)).subtract(productionConsumed)
                .add(Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO));
    }

    /**
     * Finds the most-recent {@link WheatStockEntity} strictly before {@code before}
     * and returns its true closing stock (including auto-production consumption).
     * <p>
     * Used to derive the opening balance for a new daily or monthly period.
     * Cross-date shifts are handled: consumption is keyed by shift-start date,
     * so a night-shift from Day 1 that ran into Day 2 is included in Day 1's
     * closing.
     *
     * @param before upper-exclusive datetime boundary
     * @return closing stock, or {@link BigDecimal#ZERO} if no prior record exists
     */
    private BigDecimal computeClosingBeforeDate(LocalDateTime before) {
        return wheatStockRepo.findLatestBeforeDate(before).map(this::computeClosingForEntity).orElse(BigDecimal.ZERO);
    }

    private void forceBusinessDateIfNeeded(WheatStockEntity entity, LocalDateTime dayStart, LocalDateTime dayEnd) {
        LocalDateTime anchor = WheatStockEntity.businessDayAnchor(dayStart);
        LocalDateTime createdAt = entity.getCreatedAt();
        if (createdAt == null
                || createdAt.toLocalDate().isBefore(anchor.toLocalDate())
                || createdAt.toLocalDate().isAfter(dayEnd.toLocalDate())) {
            wheatStockRepo.forceUpdateCreatedAt(entity.getId(), anchor);
            entity.setCreatedAt(anchor);
        }
    }

    /**
     * Builds a {@link WheatStockEntityDTO} for a given entity,
     * enriched with the auto-production consumption for that calendar day.
     */
    private WheatStockEntityDTO buildWheatStockEntityDTOWithProduction(WheatStockEntity entity, LocalDate date) {
        BigDecimal productionConsumed = computeProductionConsumedFromTables(date, date);

        BigDecimal opening = Objects.requireNonNullElse(entity.getOpening(), BigDecimal.ZERO);
        BigDecimal received = Objects.requireNonNullElse(entity.getReceived(), BigDecimal.ZERO);
        BigDecimal consumed = Objects.requireNonNullElse(entity.getConsumed(), BigDecimal.ZERO);
        BigDecimal adjustment = Objects.requireNonNullElse(entity.getAdjustment(), BigDecimal.ZERO);

        BigDecimal total = opening.add(received);
        BigDecimal closing = total.subtract(consumed).subtract(productionConsumed).add(adjustment);

        // id is declared in BaseDTO (not in WheatStockEntityDTO), so Lombok @Builder
        // does not
        // expose .id() — set it on the object after building.
        WheatStockEntityDTO dto = WheatStockEntityDTO.builder().opening(opening).received(received).consumed(consumed)
                .adjustment(adjustment).productionConsumed(productionConsumed).total(total).closing(closing).build();
        dto.setId(entity.getId());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        dto.setCreatedBy(entity.getCreatedBy());
        dto.setUpdatedBy(entity.getUpdatedBy());
        dto.setAssociatedMillIds(entity.getAssociatedMillIds());
        return dto;
    }

    private Long collectAllHessianBag(List<UnloadingReport> unloadingReports) {
        Map<Long, Shipment> shipmentsById = loadShipmentsForReports(unloadingReports);
        return unloadingReports.stream()
                .mapToLong(report -> sumHessianBags(report, shipmentsById))
                .sum();
    }

    private Long collectAllPlasticBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream().mapToLong(this::sumPlasticBags).sum();
    }

    private ReprocessingDTO mapFromEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}
