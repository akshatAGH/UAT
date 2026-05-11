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
     * Adds to {@link WheatStockEntity#received} for the calendar day of {@code receivedAt}.
     * <p>
     * This is used by inward flows to attribute received wheat to a specific business date
     * (e.g. weighment time vs payment-complete time), while keeping all daily stock math
     * consistent (opening = previous day's true closing).
     */
    @Transactional
    public void addReceivedForDate(LocalDateTime receivedAt, BigDecimal deltaKg) {
        if (receivedAt == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0) return;

        LocalDate date = receivedAt.toLocalDate();
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(23, 59, 59);

        List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);
        WheatStockEntity entity;
        if (dayEntries.isEmpty()) {
            BigDecimal opening = computeClosingBeforeDate(dayStart);
            entity = WheatStockEntity.builder()
                    .opening(opening)
                    .received(deltaKg)
                    .consumed(BigDecimal.ZERO)
                    .adjustment(BigDecimal.ZERO)
                    .build();
        } else {
            entity = dayEntries.get(0);
            entity.setReceived(Objects.requireNonNullElse(entity.getReceived(), BigDecimal.ZERO).add(deltaKg));
        }
        wheatStockRepo.save(entity);
    }

    // ==================== FEATURE 1 : Auto wheat consumption from production ====================

    /**
     * Auto-deducts wheat consumed when production data is entered.
     * Called from {@link com.upheadmanagment.millmitra.service.production.ProductionService}
     * after every successful production save.
     *
     * @param shiftId         the shift ID
     * @param consumptionDate the calendar date of the shift's start
     * @param deltaKg         additional wheat consumed (bags × bagWeight in kg)
     */
    @Transactional
    public void updateWheatConsumption(String shiftId, LocalDate consumptionDate, BigDecimal deltaKg) {
        if (shiftId == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0) return;
        WheatProductionConsumption consumption = wheatProductionConsumptionRepo
                .findByShiftIdAndDeletedFalse(shiftId)
                .orElse(WheatProductionConsumption.builder()
                        .shiftId(shiftId)
                        .consumptionDate(consumptionDate)
                        .consumedKg(BigDecimal.ZERO)
                        .build());
        consumption.setConsumedKg(Objects.requireNonNullElse(consumption.getConsumedKg(), BigDecimal.ZERO).add(deltaKg));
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
        if (shiftId == null || deltaKg == null || deltaKg.compareTo(BigDecimal.ZERO) == 0) return;
        wheatProductionConsumptionRepo.findByShiftIdAndDeletedFalse(shiftId).ifPresent(consumption -> {
            BigDecimal current = Objects.requireNonNullElse(consumption.getConsumedKg(), BigDecimal.ZERO);
            consumption.setConsumedKg(current.subtract(deltaKg));
            wheatProductionConsumptionRepo.save(consumption);
        });
    }

    // ==================== FEATURE 2 : Admin wheat stock adjustment ====================

    /**
     * Admin: Add or update the manual wheat stock adjustment for a specific date.
     * If a {@link WheatStockEntity} already exists for that date it is updated;
     * otherwise a new record is created whose opening equals the previous day's
     * true closing (opening + received − consumed − productionConsumed + adjustment).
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
    public WheatStockEntityDTO addWheatAdjustment(LocalDateTime date, BigDecimal adjustment, String remarks) throws JsonProcessingException {
        LocalDateTime dayStart = date.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = date.toLocalDate().atTime(23, 59, 59);

        List<WheatStockEntity> entities = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);
        WheatStockEntity entity;
        if (entities.isEmpty()) {
            // No record for this date – create one whose opening = previous day's true closing
            // (includes production consumption so cross-date shifts are accounted for)
            BigDecimal prevClosing = computeClosingBeforeDate(dayStart);
            entity = WheatStockEntity.builder()
                    .opening(prevClosing)
                    .received(BigDecimal.ZERO)
                    .consumed(BigDecimal.ZERO)
                    .adjustment(adjustment)
                    .build();
            log.info("WheatStockAdjustment: creating new WheatStockEntity for {} with adjustment={}; opening(prev closing)={}",
                    date.toLocalDate(), adjustment, prevClosing);
        } else {
            // Record already exists for today – just update the adjustment value
            entity = entities.get(0);
            entity.setAdjustment(adjustment);
            log.info("WheatStockAdjustment: updating existing WheatStockEntity id={} with adjustment={}", entity.getId(), adjustment);
        }
        entity = wheatStockRepo.save(entity);
        return buildWheatStockEntityDTOWithProduction(entity, date.toLocalDate());
    }

    /**
     * Admin: Update the adjustment field of an existing wheat stock record by its ID.
     * Only the {@code adjustment} field is changed; opening, received and consumed remain intact.
     *
     * @param id         the ID of the {@link WheatStockEntity} to update
     * @param adjustment new adjustment amount in kg (positive = add, negative = reduce)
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
        return buildWheatStockEntityDTOWithProduction(entity, entity.getCreatedAt().toLocalDate());
    }

    // ==================== FEATURE 3 : Monthly wheat stock summary with moisture ====================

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
        List<WheatStockEntity> monthEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                startDate.atStartOfDay(), endDate.atTime(23, 59, 59));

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
        MonthlyWheatMoisture moistureEntry = monthlyWheatMoistureRepo
                .findByYearAndMonthAndDeletedFalse(year, month)
                .orElse(null);
        BigDecimal moisturePercentage = (moistureEntry != null && moistureEntry.getMoisturePercentage() != null)
                ? moistureEntry.getMoisturePercentage()
                : BigDecimal.ZERO;

//        BigDecimal closingBeforeMoisture = openingStock
//                .add(received)
//                .subtract(totalConsumed)
//                .add(adjustment);
        BigDecimal closingBeforeMoisture = totalConsumed;

        BigDecimal moistureDeductionKg = closingBeforeMoisture.compareTo(BigDecimal.ZERO) > 0
                ? closingBeforeMoisture.multiply(moisturePercentage).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal closingStock = closingBeforeMoisture.subtract(moistureDeductionKg);

        return MonthlyWheatStockSummaryDTO.builder()
                .year(year)
                .month(month)
                .monthName(startDate.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .openingStock(openingStock)
                .received(received)
                .manualConsumed(manualConsumed)
                .productionConsumed(productionConsumed)
                .totalConsumed(totalConsumed)
                .adjustment(adjustment)
                .moisturePercentage(moisturePercentage)
                .moistureDeductionKg(moistureDeductionKg)
                .closingStock(closingStock)
                .build();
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
        MonthlyWheatMoisture moisture = monthlyWheatMoistureRepo
                .findByYearAndMonthAndDeletedFalse(year, month)
                .orElse(MonthlyWheatMoisture.builder()
                        .year(year)
                        .month(month)
                        .build());
        moisture.setMoisturePercentage(moisturePercentage);
        moisture.setNotes(notes);
        return monthlyWheatMoistureRepo.save(moisture);
    }

    // ==================== EXISTING METHODS (updated to include production consumption & adjustment) ====================

    /**
     * Retrieves a summary of wheat stock for the specified date and mills.
     */
    public WheatStockSummeryDTO getWheatStockSummery(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<UnloadingReport> unloadingReports;
        if (Objects.isNull(millIds)) {
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate, requestDate.withHour(23).withMinute(59).withSecond(59));
        } else {
            String millJson = objectMapper.writeValueAsString(millIds);
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate, requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        }
        Long juteBag = collectAllJuteBag(unloadingReports);
        Long plasticBag = collectAllPlasticBag(unloadingReports);
        return WheatStockSummeryDTO.builder()
                .wheatStock(getWheatStock(requestDate, millIds))
                .productStocks(getStockStatement(requestDate, millIds))
                .reprocessing(getReprocessing(requestDate, millIds))
                .hessianBag(juteBag)
                .hdpeBag(plasticBag)
                .build();
    }

    /**
     * Retrieves a per-day wheat stock summary list across a date range.
     * <p>
     * <ul>
     *   <li><b>wheatStock</b> – one {@link WheatStockEntityDTO} per calendar day in [fromDate, toDate].
     *       Each day's opening equals the true closing of the previous day;
     *       received / consumed / adjustment come from that day's {@link WheatStockEntity} (zero if absent);
     *       productionConsumed is computed from production tables for that day;
     *       closing = opening + received − consumed − productionConsumed + adjustment.</li>
     *   <li><b>productStocks</b> – latest stock statement per product as of {@code toDate}.</li>
     *   <li><b>reprocessing</b> – all reprocessing records created within the range.</li>
     *   <li><b>hessianBag / hdpeBag</b> – totals from all unloading reports in range.</li>
     * </ul>
     *
     * @param fromDate start date (inclusive); defaults to today when null
     * @param toDate   end date (inclusive); defaults to {@code fromDate} when null
     * @return {@link WheatStockRangeSummaryDTO}
     */
    public WheatStockRangeSummaryDTO getWheatStockSummeryByDateRange(LocalDate fromDate, LocalDate toDate) throws JsonProcessingException {
        if (fromDate == null) fromDate = LocalDate.now();
        if (toDate == null) toDate = fromDate;

        LocalDateTime rangeStart = fromDate.atStartOfDay();
        LocalDateTime rangeEnd = toDate.atTime(23, 59, 59);

        // Build per-day wheat stock entries
        // Running opening starts as the true closing just before fromDate
        BigDecimal runningOpening = computeClosingBeforeDate(rangeStart);

        List<WheatStockEntityDTO> wheatStockList = new ArrayList<>();
        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.atTime(23, 59, 59);

            List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);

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
            BigDecimal closing = total
                    .subtract(manualConsumed)
                    .subtract(productionConsumed)
                    .add(adjustment);

            WheatStockEntityDTO dayDTO = WheatStockEntityDTO.builder()
                    .opening(runningOpening)
                    .received(received)
                    .consumed(manualConsumed)
                    .adjustment(adjustment)
                    .productionConsumed(productionConsumed)
                    .total(total)
                    .closing(closing)
                    .build();
            // Propagate DB identity fields when a persisted record exists for this day
            if (entityId != null) dayDTO.setId(entityId);
            if (entityCreatedAt != null) dayDTO.setCreatedAt(entityCreatedAt);
            wheatStockList.add(dayDTO);

            // Next day's opening = this day's closing
            runningOpening = closing;
            cursor = cursor.plusDays(1);
        }

        // Unloading reports – bag counts across full range
        List<UnloadingReport> unloadingReports = unloadingReportRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd);

        // Reprocessing – all records within range
        List<ReprocessingDTO> reprocessingList = reprocessingRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd)
                .stream().map(this::mapFromEntity).toList();

        return WheatStockRangeSummaryDTO.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .wheatStock(wheatStockList)
                .productStocks(getStockStatementByDateRange(fromDate, toDate))
                .reprocessing(reprocessingList)
                .hessianBag(collectAllJuteBag(unloadingReports))
                .hdpeBag(collectAllPlasticBag(unloadingReports))
                .build();
    }

    /**
     * Retrieves a date-aware in-stock summary for the UI report, keeping the existing production range summary intact.
     */
    public WheatStockRangeReportDTO getInStockSummaryByDateRange(LocalDate fromDate, LocalDate toDate) throws JsonProcessingException {
        if (fromDate == null) fromDate = LocalDate.now();
        if (toDate == null) toDate = fromDate;
        if (toDate.isBefore(fromDate)) {
            LocalDate swap = fromDate;
            fromDate = toDate;
            toDate = swap;
        }

        LocalDateTime rangeStart = fromDate.atStartOfDay();
        LocalDateTime rangeEnd = toDate.atTime(23, 59, 59);

        BigDecimal runningOpening = computeClosingBeforeDate(rangeStart);
        List<WheatStockRangeDayDTO> wheatStockList = new ArrayList<>();

        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.atTime(23, 59, 59);

            List<WheatStockEntity> dayEntries = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd);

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

            BigDecimal productionConsumed = computeProductionConsumedFromTables(cursor, cursor);
            BigDecimal total = runningOpening.add(received);
            BigDecimal closing = total.subtract(manualConsumed).subtract(productionConsumed).add(adjustment);

            wheatStockList.add(WheatStockRangeDayDTO.builder()
                    .id(entityId)
                    .date(cursor)
                    .opening(runningOpening)
                    .received(received)
                    .consumed(manualConsumed)
                    .productionConsumed(productionConsumed)
                    .total(total)
                    .adjustment(adjustment)
                    .closing(closing)
                    .build());

            runningOpening = closing;
            cursor = cursor.plusDays(1);
        }

        List<WheatStockRangeProductDTO> productStocks = buildInStockProductStocksByDateRange(fromDate, toDate);
        List<UnloadingReport> unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd);

        return WheatStockRangeReportDTO.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .wheatStock(wheatStockList)
                .productStocks(productStocks)
                .reprocessing(reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd)
                        .stream().map(this::mapFromEntity).toList())
                .hessianBag(collectAllJuteBag(unloadingReports))
                .hdpeBag(collectAllPlasticBag(unloadingReports))
                .build();
    }

    /**
     * Creates or updates a reprocessing entry based on the provided DTO.
     */
    public ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findByShiftIdAndDeletedFalse(reprocessingDTO.getShiftId()).orElse(modelMapper.map(reprocessingDTO, Reprocessing.class));
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    /**
     * Retrieves the wheat stock for the specified date and mills.
     * Now includes auto-calculated productionConsumed and admin adjustment in the closing balance.
     */
    public WheatStockEntityDTO getWheatStock(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<WheatStockEntity> wheatStockEntity;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalseAndMillIdIn(
                    requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                    requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59));
        }

        // Fetch auto-calculated production consumption for the day directly from production tables
        BigDecimal productionConsumed = computeProductionConsumedFromTables(
                requestDate.toLocalDate(), requestDate.toLocalDate());

        WheatStockEntityDTO wheatStockEntityDTO;
        if (wheatStockEntity.isEmpty()) {
            List<WheatStockEntity> wheatStockEntityList;
            if (Objects.nonNull(millIds)) {
                String millJson = objectMapper.writeValueAsString(millIds);
                wheatStockEntityList = wheatStockRepo.findAllByOrderByCreatedAtDescAndMillIdIn(millJson);
            } else {
                wheatStockEntityList = wheatStockRepo.findAllByOrderByCreatedAtDesc();
            }
            if (wheatStockEntityList.isEmpty()) {
                return WheatStockEntityDTO.builder()
                        .productionConsumed(productionConsumed)
                        .build();
            } else {
                WheatStockEntity wheatStock = wheatStockEntityList.get(0);
                BigDecimal opening = (wheatStock.getOpening() == null ? BigDecimal.ZERO : wheatStock.getOpening())
                        .add(wheatStock.getReceived() == null ? BigDecimal.ZERO : wheatStock.getReceived())
                        .subtract(wheatStock.getConsumed() == null ? BigDecimal.ZERO : wheatStock.getConsumed())
                        .add(wheatStock.getAdjustment() == null ? BigDecimal.ZERO : wheatStock.getAdjustment());
                BigDecimal total = opening; // opening + received(0 for fallback)
                BigDecimal closing = total.subtract(productionConsumed);
                return WheatStockEntityDTO.builder()
                        .opening(opening)
                        .received(BigDecimal.ZERO)
                        .consumed(Objects.requireNonNullElse(wheatStock.getConsumed(), BigDecimal.ZERO))
                        .adjustment(Objects.requireNonNullElse(wheatStock.getAdjustment(), BigDecimal.ZERO))
                        .productionConsumed(productionConsumed)
                        .total(total)
                        .closing(closing)
                        .build();
            }
        } else {
            WheatStockEntity ws = wheatStockEntity.get(0);
            wheatStockEntityDTO = modelMapper.map(ws, WheatStockEntityDTO.class);
            wheatStockEntityDTO.setTotal(
                    Objects.requireNonNullElse(wheatStockEntityDTO.getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(wheatStockEntityDTO.getReceived(), BigDecimal.ZERO))
            );
            wheatStockEntityDTO.setProductionConsumed(productionConsumed);
            wheatStockEntityDTO.setAdjustment(Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO));
            // closing = total - manualConsumed - productionConsumed + adjustment
            wheatStockEntityDTO.setClosing(
                    wheatStockEntityDTO.getTotal()
                            .subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))
                            .subtract(productionConsumed)
                            .add(Objects.requireNonNullElse(wheatStockEntityDTO.getAdjustment(), BigDecimal.ZERO))
            );
        }
        return wheatStockEntityDTO;
    }


    /**
     * Retrieves the stock statement for the specified date and mills.
     */
    private List<StockStatementDTO> getStockStatement(LocalDateTime requestDate, List<Long> millIds) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<ProductBagMappingDTO> productBagMappingDTO = productBagMappingRepo.findAllByDeletedFalse().stream().map(super::mapFromProductBagMapping).toList();
        Map<Long, StockStatement> latestStockMap = stockStatementRepo.findLatestStockStatementsForAllProductsByDate(requestDate.withHour(23).withMinute(59).withSecond(59)).stream()
                .collect(Collectors.toMap(StockStatement::getProductBagMappingId, stockStatement -> stockStatement));
        LocalDateTime finalRequestDate = requestDate;
        return productBagMappingDTO.stream().map(
                productBagMapping -> {
                    Optional<StockStatement> optional = latestStockMap.containsKey(productBagMapping.getId()) ?
                            Optional.ofNullable(latestStockMap.get(productBagMapping.getId())) :
                            Optional.empty();

                    AtomicReference<StockStatementDTO> stockStatementDTO = new AtomicReference<>(StockStatementDTO.builder()
                            .opening(BigDecimal.ZERO)
                            .production(BigDecimal.ZERO)
                            .repackagingIn(BigDecimal.ZERO)
                            .adjustment(BigDecimal.ZERO)
                            .dispatch(BigDecimal.ZERO)
                            .build());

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
                            }
                    );

                    stockStatementDTO.get().setClosing(
                            Objects.requireNonNullElse(stockStatementDTO.get().getOpening(), BigDecimal.ZERO)
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getProduction(), BigDecimal.ZERO))
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getRepackagingIn(), BigDecimal.ZERO))
                                    .subtract(Objects.requireNonNullElse(stockStatementDTO.get().getDispatch(), BigDecimal.ZERO))
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getAdjustment(), BigDecimal.ZERO))
                    );
                    stockStatementDTO.get().setProductName(productBagMapping.getProductSKU());
                    stockStatementDTO.get().setProductSKU(productBagMapping.getProductSKU());
                    return stockStatementDTO.get();
                }).toList();
    }

    /**
     * Retrieves date-range filtered stock statements grouped by product.
     */
    private List<ProductStockRangeDTO> getStockStatementByDateRange(LocalDate fromDate, LocalDate toDate) {
        LocalDate safeFromDate = Objects.requireNonNullElse(fromDate, LocalDate.now());
        LocalDate safeToDate = Objects.requireNonNullElse(toDate, safeFromDate);
        LocalDateTime rangeStart = safeFromDate.atStartOfDay();
        LocalDateTime rangeEnd = safeToDate.atTime(23, 59, 59);

        List<ProductBagMappingDTO> products = productBagMappingRepo.findAllByDeletedFalse()
                .stream()
                .map(super::mapFromProductBagMapping)
                .toList();

        Map<Long, List<StockStatementDTO>> stockByProduct = stockStatementRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd)
                .stream()
                .map(entity -> {
                    StockStatementDTO dto = modelMapper.map(entity, StockStatementDTO.class);
                    dto.setProductBagMappingId(entity.getProductBagMappingId());
                    return dto;
                })
                .collect(Collectors.groupingBy(
                        StockStatementDTO::getProductBagMappingId,
                        Collectors.collectingAndThen(Collectors.toList(), list -> list.stream()
                                .sorted(Comparator.comparing(StockStatementDTO::getCreatedAt))
                                .toList())
                ));

        return products.stream()
                .map(product -> {
                    List<StockStatementDTO> stocks = stockByProduct
                            .getOrDefault(product.getId(), List.of())
                            .stream()
                            .peek(stock -> {
                                stock.setProductBagMapping(product);
                                stock.setProductName(product.getProductSKU());
                                stock.setProductSKU(product.getProductSKU());
                            })
                            .toList();
                    return ProductStockRangeDTO.builder()
                            .productBagMapping(product)
                            .stock(stocks)
                            .build();
                })
                .filter(productStock -> !productStock.getStock().isEmpty())
                .toList();
    }

    private List<WheatStockRangeProductDTO> buildInStockProductStocksByDateRange(LocalDate fromDate, LocalDate toDate) {
        LocalDate safeFromDate = Objects.requireNonNullElse(fromDate, LocalDate.now());
        LocalDate safeToDate = Objects.requireNonNullElse(toDate, safeFromDate);
        LocalDateTime rangeStart = safeFromDate.atStartOfDay();
        LocalDateTime rangeEnd = safeToDate.atTime(23, 59, 59);

        List<ProductBagMappingDTO> products = productBagMappingRepo.findAllByDeletedFalse()
                .stream()
                .map(super::mapFromProductBagMapping)
                .toList();

        Map<Long, List<WheatStockRangeProductRecordDTO>> stockByProduct = stockStatementRepo
                .findAllByCreatedAtBetweenAndDeletedFalse(rangeStart, rangeEnd)
                .stream()
                .map(entity -> WheatStockRangeProductRecordDTO.builder()
                        .id(entity.getId())
                        .date(entity.getCreatedAt() != null ? entity.getCreatedAt().toLocalDate() : null)
                        .productBagMappingId(entity.getProductBagMappingId())
                        .opening(entity.getOpening())
                        .production(entity.getProduction())
                        .repackagingIn(entity.getRepackagingIn())
                        .dispatch(entity.getDispatch())
                        .adjustment(entity.getAdjustment())
                        .closing(entity.getClosing())
                        .build())
                .peek(dto -> products.stream()
                        .filter(item -> item.getId().equals(dto.getProductBagMappingId()))
                        .findFirst()
                        .ifPresent(product -> {
                            dto.setProductName(product.getProductSKU());
                            dto.setProductSKU(product.getProductSKU());
                        }))
                .collect(Collectors.groupingBy(
                        WheatStockRangeProductRecordDTO::getProductBagMappingId,
                        Collectors.collectingAndThen(Collectors.toList(), list -> list.stream()
                                .sorted(Comparator.comparing(WheatStockRangeProductRecordDTO::getDate,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                                .toList())
                ));

        return products.stream()
                .map(product -> WheatStockRangeProductDTO.builder()
                        .productBagMapping(product)
                        .stock(stockByProduct.getOrDefault(product.getId(), List.of()))
                        .build())
                .filter(productStock -> !productStock.getStock().isEmpty())
                .toList();
    }

    /**
     * Retrieves the reprocessing data for the specified date and mills.
     */
    public List<ReprocessingDTO> getReprocessing(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<Reprocessing> reprocessing;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59));
        }
        return reprocessing.stream().map(this::mapFromEntity).toList();
    }

    /**
     * Retrieves a reprocessing entry by its ID.
     */
    public ReprocessingDTO getReprocessingById(Long id) {
        Reprocessing reprocessing = reprocessingRepo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        return mapFromEntity(reprocessing);
    }

    /**
     * Updates an existing reprocessing entry based on the provided DTO.
     */
    public ReprocessingDTO updateReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findById(reprocessingDTO.getId()).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    // ==================== PRIVATE HELPERS ====================

    /**
     * Computes the total wheat consumed (in kg) from actual production tables
     * for all shifts whose startTime falls within [from, to] (inclusive, date-only).
     * <p>
     * Queries both {@link com.upheadmanagment.millmitra.entity.production.TotalShiftReport}
     * (regular products) and {@link com.upheadmanagment.millmitra.entity.production.SmallPackingTotalShiftReport}
     * (internal-brand / small packing products) and converts quantities to kg using
     * {@link SalesSaudaHelper#getWeightInKg}.
     * <p>
     * This replaces {@link WheatProductionConsumptionRepo} reads so that the summary is
     * always accurate even when the async {@code WheatProductionConsumption} cache is not
     * yet populated (e.g. historical data or after a failed save).
     *
     * @param from start date (inclusive)
     * @param to   end date (inclusive)
     * @return total consumed in kg
     */
    private BigDecimal computeProductionConsumedFromTables(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(23, 59, 59);

//        BigDecimal regular = totalShiftReportRepo.findAllByShiftIdInAndDeletedFalse(shiftIds).stream()
        BigDecimal regular = shiftReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null)
                .map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null
                            ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

//        BigDecimal smallPacking = smallPackingTotalShiftReportRepo.findAllByShiftIdInAndDeletedFalse(shiftIds).stream()
        BigDecimal smallPacking = smallPackingShiftReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null)
                .map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null
                            ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return regular.add(smallPacking);
    }

    /**
     * Computes the true closing stock for a single {@link WheatStockEntity}.
     * <p>
     * Formula: {@code opening + received − manualConsumed − productionConsumed + adjustment}
     * <p>
     * Production consumption is fetched from {@link WheatProductionConsumption} keyed by
     * the entity's creation date. Because we store shift consumption on the shift's
     * <em>start</em> date, a night-shift that crosses midnight is still credited to the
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
                .subtract(Objects.requireNonNullElse(ws.getConsumed(), BigDecimal.ZERO))
                .subtract(productionConsumed)
                .add(Objects.requireNonNullElse(ws.getAdjustment(), BigDecimal.ZERO));
    }

    /**
     * Finds the most-recent {@link WheatStockEntity} strictly before {@code before}
     * and returns its true closing stock (including auto-production consumption).
     * <p>
     * Used to derive the opening balance for a new daily or monthly period.
     * Cross-date shifts are handled: consumption is keyed by shift-start date,
     * so a night-shift from Day 1 that ran into Day 2 is included in Day 1's closing.
     *
     * @param before upper-exclusive datetime boundary
     * @return closing stock, or {@link BigDecimal#ZERO} if no prior record exists
     */
    private BigDecimal computeClosingBeforeDate(LocalDateTime before) {
        return wheatStockRepo.findLatestBeforeDate(before)
                .map(this::computeClosingForEntity)
                .orElse(BigDecimal.ZERO);
    }

    /**
     * Builds a {@link WheatStockEntityDTO} for a given entity,
     * enriched with the auto-production consumption for that calendar day.
     */
    private WheatStockEntityDTO buildWheatStockEntityDTOWithProduction(WheatStockEntity entity, LocalDate date) {
        BigDecimal productionConsumed = computeProductionConsumedFromTables(date, date);

        BigDecimal total = Objects.requireNonNullElse(entity.getOpening(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(entity.getReceived(), BigDecimal.ZERO));
        BigDecimal closing = total
                .subtract(Objects.requireNonNullElse(entity.getConsumed(), BigDecimal.ZERO))
                .subtract(productionConsumed)
                .add(Objects.requireNonNullElse(entity.getAdjustment(), BigDecimal.ZERO));

        // id is declared in BaseDTO (not in WheatStockEntityDTO), so Lombok @Builder does not
        // expose .id() — set it on the object after building.
        WheatStockEntityDTO dto = WheatStockEntityDTO.builder()
                .opening(entity.getOpening())
                .received(entity.getReceived())
                .consumed(entity.getConsumed())
                .adjustment(entity.getAdjustment())
                .productionConsumed(productionConsumed)
                .total(total)
                .closing(closing)
                .build();
        dto.setId(entity.getId());
        return dto;
    }

    private Long collectAllJuteBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream()
                .map(e -> (e.getJuteQuality1() == null ? 0L : e.getJuteQuality1())
                        + (e.getJuteQuality2() == null ? 0L : e.getJuteQuality2())
                        + (e.getJuteQuality3() == null ? 0L : e.getJuteQuality3()))
                .reduce(0L, Long::sum);
    }

    private Long collectAllPlasticBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream()
                .map(e -> e.getPlasticBags() == null ? 0L : e.getPlasticBags())
                .reduce(0L, Long::sum);
    }

    private ReprocessingDTO mapFromEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}
