/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.ClaimInformation;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.InboundUpdateRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.PaymentRequest;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inward.InboundService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/inbounding")
public class InboundController {
    @Autowired
    private InboundService inboundService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Save inbound details.
     *
     * @param requestDTO the request DTO containing inbound details
     * @return ResponseEntity with the status and message of the operation
     * @throws EntityNotFoundException if the entity is not found
     * @implNote This endpoint allows the creation of a new inbound record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inbounding/create}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> saveInboundDetails(@RequestBody InboundingDTO requestDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.saveProductDetails(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Get all inbound details.
     *
     * @return ResponseEntity containing the status, message, and list of inbound details
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves all inbound details from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getInboundDetails() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getALlInboundDetails());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get inbound details by ID.
     *
     * @param id the ID of the inbound record
     * @return ResponseEntity containing the status, message, and inbound details
     * @throws EntityNotFoundException if the entity is not found
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves inbound details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get/{id}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get/{id}") // TODO: APP USE
    public ResponseEntity<Object> getInboundDetailsById(@PathVariable Long id) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetails(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update inbound details.
     *
     * @param requestDTO the request DTO containing updated inbound details
     * @return ResponseEntity with the status and message of the operation
     * @throws EntityNotFoundException if the entity is not found
     * @implNote This endpoint allows updating existing inbound record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/inbounding/update}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @PutMapping("/update") // TODO : ADMIN USE
    public ResponseEntity<Object> updateInboundDetails(@RequestBody InboundUpdateRequest requestDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.updateInboundDetails(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get inbound details by date.
     *
     * @param requestDate the date for which to retrieve inbound details
     * @return ResponseEntity containing the status, message, and list of inbound details
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves inbound details based on the provided date.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/getInboundDetailsByDate?request-date={requestDate}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/getInboundDetailsByDate") // TODO: APP USE
    public ResponseEntity<Object> getAllInboundDetailsByDate(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetailsByDate(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get inward summary based on date or date range.
     *
     * @param date     the specific date for which to retrieve the summary
     * @param fromDate the start date of the range (optional)
     * @param toDate   the end date of the range (optional)
     * @return ResponseEntity containing the status, message, and inward summary data
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves inward summary data based on the provided date or date range.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get-inward-summary?date={date}&from-date={fromDate}&to-date={toDate}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @TrackFeature("INWARD_SUMMARY_COLLECT")
    @GetMapping("/get-inward-summary") // TODO : ADMIN USE
    public ResponseEntity<Object> getInwardSummery(@RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                   @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                                   @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (date != null) {
            LocalDateTime fd = date.atStartOfDay();
            LocalDateTime td = date.atTime(23, 59, 59);
            response.setData(inboundService.getInwardSummery(fd, td, null));
        } else if (fromDate != null && toDate != null) {
            response.setData(inboundService.getInwardSummery(fromDate.atStartOfDay(), toDate.atTime(23, 59, 59), null));
        } else {
            response.setData(inboundService.getInwardSummery((LocalDateTime) null, (LocalDateTime) null, null));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/voucher-up/preview")
    public GlobalResponse<Object> previewPurchaseVoucher(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws JsonProcessingException {

        List<TallyPurchaseVoucher> vouchers =
                inboundService.getPurchaseVoucherPreview(fromDate != null ? fromDate.atStartOfDay() : null, toDate != null ? toDate.atTime(23,59,59) : null);

        return GlobalResponse.of(200, vouchers, "Tally voucher preview fetched successfully");
    }

    /**
     * Get all inbound details by date in list.
     *
     * @param requestDate the date for which to retrieve inbound details
     * @return ResponseEntity containing the status, message, and list of inbound details
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves all inbound details based on the provided date in a list format.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get-inbound-details?request-date={requestDate}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get-inbound-details") // TODO: APP USE
    public ResponseEntity<Object> getAllInboundDetails(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetailsByDateInList(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all inbound details summary.
     *
     * @param requestDate the date for which to retrieve inbound details summary
     * @return ResponseEntity containing the status, message, and inbound details summary
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves a summary of inbound details based on the provided date.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get-inbound-summery?request-date={requestDate}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get-inbound-summery") // TODO: APP USE
    public ResponseEntity<Object> getAllInboundDetailsSummery(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetailsSummery(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all inbound details without mill.
     * Supports a single-date query via {@code requestDate}, or a date-range query via {@code from-date} + {@code to-date}.
     * When {@code from-date} and {@code to-date} are both supplied they take precedence.
     *
     * @param requestDate single date filter (optional)
     * @param fromDate    start of date range (optional; requires to-date)
     * @param toDate      end of date range (optional; requires from-date)
     * @return ResponseEntity containing the status, message, and list of inbound details
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves all inbound details without mill based on the provided date.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/getInboundDetailsWithoutMill?requestDate={date}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/getInboundDetailsWithoutMill")
    /// TODO : ADMIN USE
    public ResponseEntity<Object> getAllInboundDetailsWithoutMill(
            @RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        List<InboundResponseDTO> inboundResponseDTOs;
        if (fromDate != null && toDate != null) {
            inboundResponseDTOs = inboundService.getInboundDetailsByDate(fromDate.atStartOfDay(), toDate.atTime(23,59,59), false, null);
        } else {
            inboundResponseDTOs = inboundService.getInboundDetailsByDate(requestDate != null ? requestDate.atStartOfDay() : null);
        }
        response.setData(inboundResponseDTOs);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update payment status.
     *
     * @param paymentRequest the request containing payment details
     * @return ResponseEntity with the status and message of the operation
     * @throws EntityNotFoundException if the entity is not found
     * @implNote This endpoint allows updating the payment status for an inbound record.
     * @apiNote {@code PUT /api/v1/mill-mitra/inbounding/payment-complete}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @TrackFeature("TRUCK_PAYMENT_MAKE")
    @PutMapping("/payment-complete") // TODO: APP USE
    public ResponseEntity<Object> updatePaymentStatus(@RequestBody PaymentRequest paymentRequest) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.paymentComplete(paymentRequest));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get claim information for a specific inbound ID.
     *
     * @param inboundId the ID of the inbound record
     * @return ResponseEntity containing the status, message, and claim information
     * @throws EntityNotFoundException if the entity is not found
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint retrieves claim information based on the provided inbound ID.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get-claim-information?inboundId={inboundId}}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get-claim-information") // TODO : ADMIN USE // TODO: APP USE
    public ResponseEntity<Object> getClaimInformation(@RequestParam(name = "inboundId") Long inboundId) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getClaimInformation(inboundId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update claim information for a specific inbound ID.
     *
     * @param claimInformation the claim information to update
     * @param inboundId        the ID of the inbound record
     * @param requestStatus    the status of the request
     * @return ResponseEntity with the status and message of the operation
     * @implNote This endpoint allows updating claim information for an inbound record.
     * @apiNote {@code PUT /api/v1/mill-mitra/inbounding/update-claim-information}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @TrackFeature("CLAIM_INFORMATION_UPDATE")
    @PutMapping("/update-claim-information") // TODO : ADMIN USE // TODO: APP USE
    public ResponseEntity<Object> updateClaimInformation(@RequestBody ClaimInformation claimInformation,
                                                         @RequestParam(name = "inboundId") Long inboundId,
                                                         @RequestParam(name = "requestType") ResponseStatus requestStatus) {
        inboundService.updateClaimInformation(claimInformation, inboundId, requestStatus);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData("Claim information updated successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all claim reports.
     *
     * @return ResponseEntity containing the status, message, and list of claim reports
     * @implNote This endpoint retrieves all claim reports from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/get-all-claim-reports}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @GetMapping("/get-all-claim-reports")
    public ResponseEntity<Object> getAllClaimReports(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "count", required = false, defaultValue = "0") int count
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getClaimReport(
                fromDate != null ? fromDate.atStartOfDay() : LocalDateTime.now().with(LocalTime.MIN),
                toDate != null ? toDate.atTime(23,59,59) : LocalDateTime.now().with(LocalTime.MAX),
                count
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @RequestMapping(
            value = "/assign-godown",
            method = {RequestMethod.POST, RequestMethod.PATCH}
    ) // TODO : ADMIN USE // TODO: APP USE
    public ResponseEntity<Object> updateGodown(@RequestParam Long inboundId, @RequestParam Long godownId) throws EntityNotFoundException {
        inboundService.godownAssign(inboundId, godownId);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(null);
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * getAverageQc
     * <p>
     * Retrieves the average quality check details for a given shipment ID.
     * <p>
     * Logic:
     * - Calls the service to calculate average QC values.
     *
     * @param shipmentId the ID of the shipment
     * @return ResponseEntity containing the average QC details
     */
    @GetMapping("/average-qc")
    public ResponseEntity<Object> getAverageQc(@RequestParam Long shipmentId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getAverageQcByShipmentId(shipmentId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
