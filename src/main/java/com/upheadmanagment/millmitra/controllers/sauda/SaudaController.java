/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.annotation.LogApiRequest;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.notification.BotPeCallbackResponse;
import com.upheadmanagment.millmitra.dto.request_response.notification.PurchaseCallBackRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.PurchaseExecutiveTransactionViewDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaBookDTO;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaListActionForPartyAndBroker;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(BaseController.BASE_URL + "/sauda")
public class SaudaController {
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private SaudaListActionForPartyAndBroker saudaListActionForPartyAndBroker;

    /**
     * Creates a draft Bhaav book.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book to be created
     * @return ResponseEntity containing a GlobalResponse with the created draft details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a draft Bhaav book.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/create-draft}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create-draft")
    @TrackFeature("CREATE_DRAFT_BHAAV") // TODO: APP USE
    public ResponseEntity<Object> createDraftBhaav(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createDraft(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing draft Bhaav book.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated draft details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the update of an existing draft Bhaav book.
     * @apiNote {@code PUT /api/v1/mill-mitra/sauda/update-draft}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update-draft") // TODO: APP USE
    public ResponseEntity<Object> updateDraft(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.editDraft(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Processes a draft Bhaav book.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book to be processed
     * @return ResponseEntity containing a GlobalResponse with the processed draft details
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the processing of a draft Bhaav book.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/draft-process}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/draft-process")
    @TrackFeature("PROCESS_DRAFT_BHAAV")  // TODO: APP USE
    public ResponseEntity<Object> processDraftBhaav(@RequestBody BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.processBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all draft Bhaav books based on the provided date.
     *
     * @param requestDate the date for which to retrieve draft Bhaav books
     * @return ResponseEntity containing a GlobalResponse with the list of draft Bhaav books
     * @throws InvalidArgumentException if the provided date is invalid
     * @throws AppException             if an application-specific error occurs
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint fetches all draft Bhaav books for a specific date.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/draft/by-date}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/draft/by-date") // TODO: APP USE
    public ResponseEntity<Object> getAllDraftBhaavByDateBases(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException, AppException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllDraft(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all requested draft Bhaav books based on the provided date.
     *
     * @param requestDate the date for which to retrieve requested draft Bhaav books
     * @return ResponseEntity containing a GlobalResponse with the list of requested draft Bhaav books
     * @throws InvalidArgumentException if the provided date is invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint fetches all requested draft Bhaav books for a specific date.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/requested-draft/by-date}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/requested-draft/by-date") // TODO: APP USE
    public ResponseEntity<Object> getAllRequestedDraftBhaavByDateBases(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllRequestDraft(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new Bhaav book.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book to be created
     * @return ResponseEntity containing a GlobalResponse with the created Bhaav book details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new Bhaav book.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create") // TODO: APP USE
    public ResponseEntity<Object> createSauda(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all Bhaav books with pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of Bhaav books
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all Bhaav books, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllSauda(@RequestParam(defaultValue = "0", required = false) int page,
                                              @RequestParam(defaultValue = "10", required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllBhaav(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all Bhaav books based on the provided date.
     *
     * @param requestDate the date for which to retrieve Bhaav books
     * @return ResponseEntity containing a GlobalResponse with the list of Bhaav books for the specified date
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint fetches all Bhaav books for a specific date.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-by-date}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-by-date") // TODO: APP USE
    public ResponseEntity<Object> getAllByDateBases(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllBhaavBaseOnDate(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deactivates a Bhaav book.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book to be deactivated
     * @return ResponseEntity containing a GlobalResponse with the deactivated Bhaav book details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @implNote This endpoint allows the deactivation of a Bhaav book.
     * @apiNote {@code PUT /api/v1/mill-mitra/sauda/makeBhaavDeactivate}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/makeBhaavDeactivate") // TODO: APP USE
    public ResponseEntity<Object> makeBhaavDeactivate(@RequestBody BhaavBookDTO bhaavBookDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.deActiveBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Makes a purchase request from WhatsApp.
     *
     * @param bhaavResponseDTO the DTO containing details of the purchase request
     * @return ResponseEntity containing a GlobalResponse with the result of the request
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint processes a purchase request made via WhatsApp.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/make-a-request}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/make-a-request")
    @LogApiRequest(type = "PURCHASE_REQUEST_FROM_WHATSAPP")
    public ResponseEntity<Object> makeARequest(@RequestBody PurchaseCallBackRequest bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.makeRequest(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all purchase requests based on the provided Bhaav ID.
     *
     * @param bhaavId the ID of the Bhaav for which to retrieve requests
     * @return ResponseEntity containing a GlobalResponse with the list of purchase requests
     * @throws InvalidArgumentException if the provided Bhaav ID is invalid
     * @implNote This endpoint fetches all purchase requests for a specific Bhaav ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-all-requests?bhaav-id={bhaavId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-requests") // TODO: APP USE
    public ResponseEntity<Object> getAllRequests(@RequestParam(name = "bhaav-id") Long bhaavId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllRequest(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all purchase requests based on the provided date.
     *
     * @param requestDate the date for which to retrieve requests
     * @return ResponseEntity containing a GlobalResponse with the list of requests for the specified date
     * @implNote This endpoint fetches all purchase requests for a specific date.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-all-requests-by-date?request-date={requestDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-requests-by-date") // TODO: APP USE
    public ResponseEntity<Object> getAllRequestsByDate(@RequestParam(name = "request-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaReport(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Processes the executive response for a purchase request.
     *
     * @param bhaavResponseDTO the DTO containing details of the executive response
     * @return ResponseEntity containing a GlobalResponse with the result of the executive response
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint processes the executive response for a purchase request.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/executive-response}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/executive-response") // TODO: APP USE
    public ResponseEntity<Object> executiveResponse(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.purchaseExecutiveProcess(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all forwarded requests based on the provided date.
     *
     * @param requestDate the date for which to retrieve forwarded requests
     * @return ResponseEntity containing a GlobalResponse with the list of forwarded requests
     * @throws InvalidArgumentException if the provided date is invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint fetches all forwarded requests for a specific date.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-forwarded-requests?request-date={requestDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-forwarded-requests") // TODO: APP USE
    public ResponseEntity<Object> getForwardedRequests(@RequestParam(name = "request-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllForwardRequest(requestDate != null ? requestDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Processes a purchase head action based on the provided Bhaav response.
     *
     * @param bhaavResponseDTO the DTO containing details of the Bhaav response
     * @return ResponseEntity containing a GlobalResponse with the result of the purchase head action
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint processes a purchase head action based on the provided Bhaav response.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/purchase-head-action}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/purchase-head-action") // TODO: APP USE
    public ResponseEntity<Object> purchaseHeadAction(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.processForwardRequest(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Sauda reports based on the provided date range.
     *
     * @param fromDate the start date of the range (optional)
     * @param toDate   the end date of the range (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of Sauda reports
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches all Sauda reports for a specific date range.
     * @apiNote {@code GET /api/v1/mill-mitra/saudaReport?from-date={fromDate}&to-date={toDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/saudaReport") // TODO : ADMIN USE
    @TrackFeature("PURCHASE_SAUDA_REPORT") // Assuming this is the correct feature name for tracking
    public ResponseEntity<Object> saudaReport(@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                              @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSauda(fromDate != null ? fromDate.atStartOfDay() : null, toDate != null ? toDate.atTime(23,59,59) : null, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/purchase-executive/pending-transactions-ui")
    @TrackFeature("PURCHASE_EXECUTIVE_PENDING_TRANSACTIONS_UI")
    public ResponseEntity<Object> purchaseExecutivePendingTransactions(@RequestParam(name = "from-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                                                       @RequestParam(name = "to-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        GlobalResponse<List<PurchaseExecutiveTransactionViewDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getPurchaseExecutiveTransactions(fromDate != null ? fromDate.atStartOfDay() : null, toDate != null ? toDate.atTime(23,59,59) : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/deal/edit")
    @TrackFeature("PURCHASE_EDIT_DEAL")
    public ResponseEntity<Object> editDeal(@RequestBody SaudaBookDTO requestDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.editDeal(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Sauda reports based on the provided status and date.
     *
     * @param fromDate the date for which to retrieve Sauda reports (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of Sauda reports by status
     * @implNote This endpoint fetches all Sauda reports based on the provided status and date.
     * @apiNote {@code GET /api/v1/mill-mitra/saudaReport/byStatus?request-date={fromDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/saudaReport/byStatus")
    @TrackFeature("PURCHASE_SAUDA_REPORT_BY_STATUS")
    public ResponseEntity<Object> saudaReport(@RequestParam(name = "request-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaListByStatus(ResponseStatus.COMMIT, fromDate != null ? fromDate.atStartOfDay() : null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Sauda reports based on the provided broker or party ID.
     *
     * @param bhaavResponseDTO the DTO containing details of the broker or party ID
     * @return ResponseEntity containing a GlobalResponse with the list of Sauda reports
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches all Sauda reports based on the provided broker or party ID.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda-report/base-on-id}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/sauda-report/base-on-id") // TODO: APP USE
    public ResponseEntity<Object> saudaReportBaseOnBrokerOrPartyId(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaByPartyOrBroker(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Commits a direct Sauda request.
     *
     * @param bhaavResponseDTO the DTO containing details of the Bhaav response
     * @return ResponseEntity containing a GlobalResponse with the result of the commit
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint processes a direct Sauda commit request.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda-direct-commit}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/sauda-direct-commit") // TODO: APP USE
    public ResponseEntity<Object> saudaDirectCommit(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.requestWithCommit(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a standalone Sauda request.
     *
     * @param bhaavResponseDTO the DTO containing details of the Bhaav response
     * @return ResponseEntity containing a GlobalResponse with the created standalone Sauda details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint allows the creation of a standalone Sauda request.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/standalone-sauda}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/standalone-sauda") // TODO: APP USE
    @TrackFeature("PURCHASE_STANDALONE_SAUDA_CREATE")
    public ResponseEntity<Object> createStandaloneSauda(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createStandaloneSauda(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the truck summary based on the provided Bhaav ID.
     *
     * @param bhaavId the ID of the Bhaav for which to retrieve the truck summary
     * @return ResponseEntity containing a GlobalResponse with the truck summary data
     * @throws InvalidArgumentException if the provided Bhaav ID is invalid
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @implNote This endpoint fetches the truck summary for a specific Bhaav ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/truck-summary?bhaavId={bhaavId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/truck-summary") // TODO: APP USE
    public ResponseEntity<Object> truckSummary(@RequestParam Long bhaavId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.collectTargetTruckStatus(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Sends an SMS to users who have not received their Sauda.
     *
     * @param bhaavBookDTO the DTO containing details of the Bhaav book for which to send SMS
     * @return ResponseEntity containing a GlobalResponse with the result of the SMS sending operation
     * @throws EntityNotFoundException if the provided data references an entity that does not exist
     * @implNote This endpoint sends SMS to users who have not received their Sauda.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/send-sms}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/send-sms") // TODO: APP USE
    public ResponseEntity<Object> sendSMSToUnReceivedUser(@RequestBody BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.sendSMSToUnReceivedUser(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the count of successful SMS sent for a specific Bhaav ID.
     *
     * @param bhaavId the ID of the Bhaav for which to retrieve the SMS count
     * @return ResponseEntity containing a GlobalResponse with the count of successful SMS
     * @throws InvalidArgumentException if the provided Bhaav ID is invalid
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @implNote This endpoint fetches the count of successful SMS sent for a specific Bhaav ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-success-sms-count?bhaavId={bhaavId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-success-sms-count")// TODO: APP USE
    public ResponseEntity<Object> getSuccessSMSCount(@RequestParam(name = "bhaavId") Long bhaavId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.collectGetSMSCount(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all merchant details based on the provided Bhaav ID.
     *
     * @param bhaavId the ID of the Bhaav for which to retrieve merchant details
     * @return ResponseEntity containing a GlobalResponse with the list of merchant details
     * @throws InvalidArgumentException if the provided Bhaav ID is invalid
     * @implNote This endpoint fetches all merchant details for a specific Bhaav ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-all-merchant-details?bhaavId={bhaavId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-merchant-details") // TODO: APP USE
    public ResponseEntity<Object> getAllMerchantDetails(@RequestParam(name = "bhaavId") Long bhaavId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaListActionForPartyAndBroker.getPartyAndBrokerListWithAction(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all merchant details with SMS status based on the provided Bhaav ID.
     *
     * @param bhaavId the ID of the Bhaav for which to retrieve merchant details with SMS status
     * @param state   the state filter for the merchant details (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of merchant details with SMS status
     * @throws InvalidArgumentException if the provided Bhaav ID is invalid
     * @implNote This endpoint fetches all merchant details with SMS status for a specific Bhaav ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/get-all-merchant-sms-status?bhaavId={bhaavId}&state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-merchant-sms-status") // TODO: APP USE
    public ResponseEntity<Object> getAllMerchantDetailsWithSMS(@RequestParam(name = "bhaavId") Long bhaavId, @RequestParam(name = "state", required = false) String state) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaListActionForPartyAndBroker.getPartyAndBrokerListWithMassageStatus(bhaavId, state));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Cancels a Sauda request based on the provided request ID.
     *
     * @param requestId the ID of the request to be canceled
     * @return ResponseEntity containing a GlobalResponse with the result of the cancellation
     * @throws InvalidArgumentException if the provided request ID is invalid
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @implNote This endpoint allows the cancellation of a Sauda request.
     * @apiNote {@code PUT /api/v1/mill-mitra/sauda/cancel-sauda?requestId={requestId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/cancel-sauda") // TODO: APP USE
    @TrackFeature("PURCHASE_SAUDA_CANCEL")
    public ResponseEntity<Object> cancelSauda(@RequestParam(name = "requestId") Long requestId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.cancelSauda(requestId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Sauda reports without a specific date and time.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of Sauda reports without date and time
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches all Sauda reports without a specific date and time.
     * @apiNote {@code GET /api/v1/mill-mitra/saudaReportWithoutDate}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/saudaReportWithoutDate")
    public ResponseEntity<Object> saudaReportWithoutDate() throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaWithoutDateAndTime());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves negotiation information for WhatsApp based on the provided requirement ID and mobile number.
     *
     * @param negotiationInfoItem the item containing requirement ID and mobile number
     * @return ResponseEntity containing the negotiation information for WhatsApp
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @implNote This endpoint fetches negotiation information for WhatsApp.
     * @apiNote {@code POST /api/v1/mill-mitra/sauda/get-negotiation/whatsapp}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    /**
     * Retrieves negotiation information for WhatsApp based on the provided requirement ID and mobile number.
     * Response follows the MillMitra ↔ BotPe Integration Flow Document structure.
     * All original data (negotiationId, bhaav, negotiatedBhaav, truck) is preserved in the {@code data} field.
     *
     * @param negotiationInfoItem the item containing requirement ID and mobile number
     * @return BotPeCallbackResponse with full negotiation form data
     */
    @PostMapping("/get-negotiation/whatsapp")
    public ResponseEntity<Object> negotiationInformationForWhatsApp(@RequestBody NegotiationInfoItem negotiationInfoItem) throws InvalidArgumentException, EntityNotFoundException {
        var info = saudaService.getWhatsAppNegotiationInformation(negotiationInfoItem.requirement_id(), negotiationInfoItem.mobile_number());
        long expiry = LocalDate.now().atTime(17, 0).atZone(ZoneId.of("Asia/Kolkata")).toEpochSecond();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("negotiationId", info.negotiationId());
        data.put("bhaav", info.bhaav());
        data.put("negotiatedBhaav", info.negotiatedBhaav());
        data.put("truck", info.truck());
        BotPeCallbackResponse response = new BotPeCallbackResponse(
                negotiationInfoItem.requirement_id(),
                new BotPeCallbackResponse.UserInfo("", negotiationInfoItem.mobile_number()),
                "negotiation",
                List.of("trucks", "price"),
                5.0,
                expiry,
                null,
                data
        );
        return new ResponseEntity<>(response, org.springframework.http.HttpStatus.OK);
    }

    // ── Sauda Visibility ─────────────────────────────────────────────────────

    /**
     * Toggle the visibility of a sauda across the whole application.
     * When hidden, the sauda will not appear in any listing or detail endpoint
     * for any role — including admin.
     *
     * @param id     the SaudaBook database id
     * @param hidden {@code true} to hide, {@code false} to restore visibility
     * @apiNote {@code PATCH /api/v1/mill-mitra/sauda/{id}/visibility?hidden=true}
     */
    @PatchMapping("/{id}/visibility")
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> toggleSaudaVisibility(
            @PathVariable Long id,
            @RequestParam boolean hidden) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.toggleSaudaVisibility(id, hidden));
        return ResponseEntity.ok(response);
    }

    /**
     * Returns all saudas that are currently hidden.
     *
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/hidden-list}
     */
    @GetMapping("/hidden-list")
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> getHiddenSaudas() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getHiddenSaudas());
        return ResponseEntity.ok(response);
    }

    // ── Sauda Price Change History ────────────────────────────────────────────

    /**
     * Returns the price-change audit trail for a specific committed sauda.
     * Each entry records the old price, new price, who changed it, and when.
     *
     * @param saudaBookId the database PK of the SaudaBook whose history is requested
     * @return list of price-change records ordered newest first
     * @apiNote {@code GET /api/v1/mill-mitra/sauda/{saudaBookId}/price-history}
     * @author SUNIT MAL
     * @since 08-05-26
     */
    @GetMapping("/{saudaBookId}/price-history")
    @TrackFeature("PURCHASE_SAUDA_PRICE_HISTORY")
    public ResponseEntity<Object> getSaudaPriceHistory(@PathVariable Long saudaBookId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getSaudaPriceHistory(saudaBookId));
        return ResponseEntity.ok(response);
    }

    public record NegotiationInfoItem(
            String requirement_id,
            String mobile_number
    ) {
    }
}
