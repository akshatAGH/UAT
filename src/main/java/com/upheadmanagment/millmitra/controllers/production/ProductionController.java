/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.production;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.production.AdjustmentRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionCurrentAndPreviousShiftDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ReprocessingDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.inward.InboundService;
import com.upheadmanagment.millmitra.service.production.AdjustmentService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.SmallPackingService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(BaseController.BASE_URL + "/production")
public class ProductionController {
    @Autowired
    private ProductionService productionService;
    @Autowired
    private SmallPackingService smallPackingService;
    @Autowired
    private AdjustmentService adjustmentService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private WheatStockService wheatStockService;
    @Autowired
    private InboundService inboundService;

    /**
     * Retrieves production shift information based on the provided parameters.
     *
     * @param requestTime  the time for which the production shift information is requested
     * @param shift        the type of shift (e.g., DAY_SHIFT, NIGHT_SHIFT, ALL_DAY)
     * @param type         the type of report (optional)
     * @param smallPacking whether to retrieve small packing information (default is false)
     * @return ResponseEntity containing a GlobalResponse with the production shift information
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint fetches production shift information based on the specified parameters.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get?requestTime={requestTime}&shiftType={shift}&type={type}&smallPacking={smallPacking}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getProductionShiftInformation(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                                @RequestParam(name = "shiftType", required = false) String shift,
                                                                @RequestParam(name = "type", required = false) String type,
                                                                @RequestParam(name = "smallPacking", required = false, defaultValue = "false") boolean smallPacking,
                                                                @RequestParam(name = "chakkiRequest", required = false, defaultValue = "false") boolean chakkiRequest
    ) throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (smallPacking) {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(smallPackingService.getTotalSmallPackingReportTable(requestTime, type, false, 0L, null));
            } else {
                response.setData(smallPackingService.getSmallPackingReportTable(requestTime, Shift.valueOf(shift), type, false, 0L, null));
            }
        } else {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(productionService.getTotalShiftReportTable(requestTime, type, false, 0L, null));
            } else {
                response.setData(productionService.getShiftReportTable(requestTime, Shift.valueOf(shift), type, false, 0L, null));
            }
        }

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves production report based on the provided parameters.
     *
     * @param requestTime  the time for which the production report is requested
     * @param shift        the type of shift (e.g., DAY_SHIFT, NIGHT_SHIFT, ALL_DAY)
     * @param type         the type of report (optional)
     * @param smallPacking whether to retrieve small packing information (default is false)
     * @param millId       the ID of the mill for which the report is requested
     * @return ResponseEntity containing a GlobalResponse with the production report data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint fetches production report data based on the specified parameters.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-production-report?requestTime={requestTime}&shiftType={shift}&type={type}&smallPacking={smallPacking}&millId={millId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-production-report") // TODO : ADMIN USE
    public ResponseEntity<Object> getProductionReport(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                      @RequestParam(name = "shiftType", required = false) String shift,
                                                      @RequestParam(name = "type", required = false) String type,
                                                      @RequestParam(name = "smallPacking", required = false, defaultValue = "false") boolean smallPacking,
                                                      @RequestParam(name = "millId") Long millId,
                                                      @RequestParam(name = "chakkiRequest", required = false, defaultValue = "false") boolean chakkiRequest
    ) throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (smallPacking) {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(smallPackingService.mergeBothShift(smallPackingService.getSmallPackingReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, chakkiRequest),
                        smallPackingService.getSmallPackingReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, chakkiRequest), requestTime, type, millId, chakkiRequest));
            } else {
                response.setData(smallPackingService.getSmallPackingReportTable(requestTime, Shift.valueOf(shift), type, true, millId, chakkiRequest));
            }
        } else {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(productionService.mergeBothShift(productionService.getShiftReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, chakkiRequest),
                        productionService.getShiftReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, chakkiRequest), requestTime, type, millId, chakkiRequest));
            } else {
                response.setData(productionService.getShiftReportTable(requestTime, Shift.valueOf(shift), type, true, millId, chakkiRequest));
            }
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the Chakki report based on the provided parameters.
     *
     * @param requestTime the time for which the Chakki report is requested
     * @param shift       the type of shift (e.g., DAY_SHIFT, NIGHT_SHIFT, ALL_DAY)
     * @param type        the type of report (optional)
     * @return ResponseEntity containing a GlobalResponse with the Chakki report data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches Chakki report data based on the specified parameters.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-chakki-report?requestTime={requestTime}&shiftType={shift}&type={type}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-chakki-report")
    public ResponseEntity<Object> getChakkiReport(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                  @RequestParam(name = "shiftType", required = false) String shift,
                                                  @RequestParam(name = "type", required = false) String type) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (shift.equalsIgnoreCase("ALL_DAY")) {
            response.setData(productionService.mergeBothChakkiShift(productionService.getChakkiShiftReportTable(requestTime, Shift.NIGHT_SHIFT, type),
                    productionService.getChakkiShiftReportTable(requestTime, Shift.DAY_SHIFT, type)));
        } else {
            response.setData(productionService.getChakkiShiftReportTable(requestTime, Shift.valueOf(shift), type));
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates small packing details based on the provided production details.
     *
     * @param productionDetailsDTO the list of production details to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated small packing details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows updating small packing details in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/production/update-small-packing}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update-small-packing") // TODO : ADMIN USE
    public ResponseEntity<Object> updateSmallPacking(@RequestBody @Valid List<ProductionDetailsDTO> productionDetailsDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(smallPackingService.createSmallPackingDetails(productionDetailsDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves adjustment field information.
     *
     * @return ResponseEntity containing a GlobalResponse with the adjustment field information
     * @implNote This endpoint fetches adjustment field information from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get/adjustment-field-info}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get/adjustment-field-info")
    public ResponseEntity<Object> getAdjustmentFieldInformation() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.getAdjustmentFieldInformation());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Saves a new adjustment report.
     *
     * @param adjustmentDTO the DTO containing details for the adjustment report to be saved
     * @return ResponseEntity containing a GlobalResponse with the created adjustment report data
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint allows saving a new adjustment report in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/production/save/adjustment}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/save/adjustment")
    @TrackFeature("ADJUSTMENT_CREATE") // TODO : ADMIN USE
    public ResponseEntity<Object> saveAdjustment(
            @RequestBody AdjustmentRequestDTO adjustmentDTO
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.createAdjustmentReport(adjustmentDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing adjustment report.
     *
     * @param adjustmentDTO the DTO containing updated details for the adjustment report
     * @return ResponseEntity containing a GlobalResponse with the updated adjustment report data
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint allows updating an existing adjustment report in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/production/update/adjustment}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/update/adjustment")
    @TrackFeature("ADJUSTMENT_UPDATE")
    public ResponseEntity<Object> updateAdjustment(
            @RequestBody AdjustmentRequestDTO adjustmentDTO
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.updateAdjustmentReport(adjustmentDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves production details.
     *
     * @return ResponseEntity containing a GlobalResponse with the production details
     * @implNote This endpoint fetches production details from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-details}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-details")
    public ResponseEntity<Object> getProductionDetails() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.getProductionDetails());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves current and previous shift window details for the current time.
     *
     * @return ResponseEntity containing current shift and previous shift id with time windows
     * @throws AppException if shift resolution fails
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-shift-details}
     */
    @GetMapping("/get-shift-details")
    public ResponseEntity<Object> getCurrentAndPreviousShiftDetails() throws AppException {
        GlobalResponse<ProductionCurrentAndPreviousShiftDTO> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.getCurrentAndPreviousShiftDetails());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves default report display information.
     *
     * @return ResponseEntity containing a GlobalResponse with the default report display information
     * @implNote This endpoint fetches the default report display information from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-default-info}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-default-info")
    public ResponseEntity<Object> getDefaultReportDisplayInfo() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.getDefaultReportDisplayInfo());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the wheat stock summary.
     *
     * @param requestDate the date for which the wheat stock summary is requested (optional)
     * @return ResponseEntity containing a GlobalResponse with the wheat stock summary data
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint fetches the wheat stock summary based on the provided date.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-wheat-stock-summary?requestDate={requestDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-wheat-stock-summary") // TODO : ADMIN USE
    public ResponseEntity<Object> getWheatStockSummary(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getWheatStockSummery(requestDate, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves an aggregated wheat stock summary for a date range.
     * <p>
     * wheatStock is aggregated: opening = closing just before fromDate;
     * received/consumed/adjustment = sums across all daily records in range;
     * productionConsumed = total from production tables in range;
     * closing = opening + received − consumed − productionConsumed + adjustment.
     * productStocks = one merged entry per product per day (gaps carry forward closing).
     * hessianBag / hdpeBag = daily bag stock lists with carry-forward closing
     * (hessian receive = shipment packets − plastic bags from unloading reports).
     * reprocessing = all records within the range.
     *
     * @param fromDate start date (inclusive, yyyy-MM-dd); defaults to today when omitted
     * @param toDate   end date (inclusive, yyyy-MM-dd); defaults to fromDate when omitted
     * @return ResponseEntity containing a GlobalResponse with the range wheat stock summary
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-wheat-stock-summary/range?fromDate=2026-04-01&toDate=2026-04-30}
     */
    @GetMapping("/get-wheat-stock-summary/range")
    public ResponseEntity<Object> getWheatStockSummaryByRange(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getWheatStockSummeryByDateRange(fromDate, toDate));
//        response.setData(wheatStockService.getInStockSummaryByDateRange(fromDate, toDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Saves production details.
     *
     * @param productionDetailsDTO the DTO containing details for the production to be saved
     * @return ResponseEntity containing a GlobalResponse with the saved production details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows saving production details in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/production/save}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/save")
    @TrackFeature("PRODUCTION_ENTRY")
    public ResponseEntity<Object> saveProductionDetails(
            @RequestBody ProductionDetailsDTO productionDetailsDTO
    ) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.createProductionDetails(productionDetailsDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new reprocessing record.
     *
     * @param reprocessingDTO the DTO containing details for the reprocessing to be created
     * @return ResponseEntity containing a GlobalResponse with the created reprocessing details
     * @implNote This endpoint allows the creation of a new reprocessing record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/production/create-reprocessing}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create-reprocessing")
    @TrackFeature("REPROCESSING_CREATE")
    public ResponseEntity<Object> createReprocessing(
            @RequestBody ReprocessingDTO reprocessingDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.createReprocessing(reprocessingDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves reprocessing details by ID.
     *
     * @param id the ID of the reprocessing record to retrieve
     * @return ResponseEntity containing a GlobalResponse with the reprocessing details
     * @implNote This endpoint fetches reprocessing details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-reprocessing?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-reprocessing")
    public ResponseEntity<Object> updateReprocessing(
            @RequestParam Long id
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getReprocessingById(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a list of reprocessing record.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of reprocessing record
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint fetches all reprocessing record from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/production/get-reprocessing-list}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-reprocessing-list")
    public ResponseEntity<Object> getReprocessingList() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getReprocessing(LocalDateTime.now(), null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates reprocessing details.
     *
     * @param reprocessingDTO the DTO containing updated details for reprocessing
     * @return ResponseEntity containing a GlobalResponse with the updated reprocessing details
     * @implNote This endpoint allows updating an existing reprocessing record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/production/update-reprocessing}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update-reprocessing")
    @TrackFeature("REPROCESSING_UPDATE")
    public ResponseEntity<Object> updateReprocessing(
            @RequestBody ReprocessingDTO reprocessingDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.updateReprocessing(reprocessingDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates production details in bulk.
     *
     * @param productionDetailsList the list of ProductionDetailsDTO to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated production details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows batch updating of multiple production details in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/production/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO : ADMIN USE
    @TrackFeature("PRODUCTION_UPDATE")
    public ResponseEntity<Object> updateProductionDetails(@RequestBody @Valid List<ProductionDetailsDTO> productionDetailsList) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.insertProductionDetailsForAdmin(productionDetailsList));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // ==================== WHEAT STOCK FEATURES ====================

    /**
     * Admin: Create a new wheat stock adjustment entry for a specific date.
     * <p>
     * Creates a new {@code WheatStockEntity} carrying the previous day's closing stock
     * as opening, with the supplied adjustment value.
     * Returns {@code 400 Bad Request} if a record already exists for that date
     * — use the update endpoint ({@code PUT wheat-stock/adjustment}) instead.
     *
     * @param date       date of the adjustment (ISO date-time, time component ignored)
     * @param adjustment adjustment amount in kg (positive = add, negative = reduce)
     * @param remarks    optional reason for the adjustment
     * @return newly created {@link com.upheadmanagment.millmitra.dto.request_response.inventory.WheatStockEntityDTO}
     * @apiNote {@code POST /api/v1/mill-mitra/production/wheat-stock/adjustment}
     */
    @PostMapping("/wheat-stock/adjustment")
    @HasRole({"ADMIN"})
    @TrackFeature("WHEAT_STOCK_ADJUSTMENT_CREATE")
    public ResponseEntity<Object> createWheatAdjustment(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime date,
            @RequestParam BigDecimal adjustment,
            @RequestParam(required = false) String remarks
    ) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.addWheatAdjustment(date, adjustment, remarks));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Admin: Update the adjustment field of an existing wheat stock record by ID.
     * <p>
     * Only the {@code adjustment} field is modified; opening, received and consumed
     * values remain unchanged.
     *
     * @param id         ID of the existing {@code WheatStockEntity} to update
     * @param adjustment new adjustment amount in kg (positive = add, negative = reduce)
     * @param remarks    optional reason for the change
     * @return updated {@link com.upheadmanagment.millmitra.dto.request_response.inventory.WheatStockEntityDTO}
     * @apiNote {@code PUT /api/v1/mill-mitra/production/wheat-stock/adjustment}
     */
    /**
     * Admin: Rebuild wheat-stock received amounts from inbound final gross weights for a date range.
     * Aligns wheat stock summary with inward summary (Shyam Agro / use_final_weight mills).
     */
    @PostMapping("/wheat-stock/rebuild-received")
    @HasRole({"ADMIN"})
    @TrackFeature("WHEAT_STOCK_RECEIVED_REBUILD")
    public ResponseEntity<Object> rebuildWheatStockReceived(
            @RequestParam(name = "fromDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        inboundService.rebuildWheatStockReceivedFromInbounds(fromDate, toDate != null ? toDate : fromDate);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(Map.of("fromDate", fromDate, "toDate", toDate != null ? toDate : fromDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/wheat-stock/adjustment")
    @HasRole({"ADMIN"})
    @TrackFeature("WHEAT_STOCK_ADJUSTMENT_UPDATE")
    public ResponseEntity<Object> updateWheatAdjustment(
            @RequestParam Long id,
            @RequestParam BigDecimal adjustment,
            @RequestParam(required = false) String remarks
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.updateWheatAdjustment(id, adjustment, remarks));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get monthly wheat stock summary for a given year and month, or date range.
     * <p>
     * Aggregates daily WheatStockEntity records, auto-production consumption per shift,
     * admin adjustments, and applies the admin-input moisture deduction for that month.
     * Supports year/month or optional fromDate/toDate parameters for date range filtering.
     *
     * @param year      calendar year (e.g. 2026) - optional if fromDate supplied
     * @param month     calendar month 1–12 - optional if fromDate supplied
     * @param fromDate  optional start date (yyyy-MM-dd format); year/month extracted from this
     * @param toDate    optional end date (yyyy-MM-dd format); year/month extracted from this if fromDate year/month differs
     * @return {@link com.upheadmanagment.millmitra.dto.request_response.inventory.MonthlyWheatStockSummaryDTO}
     * @apiNote {@code GET /api/v1/mill-mitra/production/wheat-stock/monthly-summary?year=2026&month=4}
     *          or {@code GET /api/v1/mill-mitra/production/wheat-stock/monthly-summary?fromDate=2026-04-01&toDate=2026-04-30}
     */
    @GetMapping("/wheat-stock/monthly-summary")
    public ResponseEntity<Object> getMonthlyWheatStockSummary(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        // Use date range if provided, otherwise fall back to year/month
        if (fromDate != null) {
            int extractedYear = fromDate.getYear();
            int extractedMonth = fromDate.getMonthValue();
            response.setData(wheatStockService.getMonthlyWheatStockSummary(extractedYear, extractedMonth));
        } else if (year != null && month != null) {
            response.setData(wheatStockService.getMonthlyWheatStockSummary(year, month));
        } else {
            response.setData(null);
        }

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Admin: Save or update moisture percentage for a given month.
     * <p>
     * Moisture is the weight of water lost during milling.
     * The monthly wheat stock summary uses this value to compute the effective closing stock.
     *
     * @param year               calendar year (e.g. 2026)
     * @param month              calendar month 1–12
     * @param moisturePercentage moisture % (e.g. 2.50 for 2.50%)
     * @param notes              optional admin notes
     * @return saved moisture entry
     * @apiNote {@code POST /api/v1/mill-mitra/production/wheat-stock/monthly-moisture}
     */
    @PostMapping("/wheat-stock/monthly-moisture")
    @HasRole({"ADMIN"})
    @TrackFeature("WHEAT_MOISTURE_SAVE")
    public ResponseEntity<Object> saveMonthlyMoisture(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam BigDecimal moisturePercentage,
            @RequestParam(required = false) String notes
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.saveMoisture(year, month, moisturePercentage, notes));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
