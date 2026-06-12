/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.notification.BotPeCallbackResponse;
import com.upheadmanagment.millmitra.dto.request_response.notification.SalesCallbackRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.EditDirectSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.UpdateSaudaProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.UpdateBillingInformationRequest;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.sales.ProductSaudaService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/dispatch")
public class ProductBhaavBookController {

    @Autowired
    private ProductSaudaService productSaudaService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new product bhaav book.
     *
     * @param productBhaavBookDTO the DTO containing details for the product bhaav book to be created
     * @return ResponseEntity containing a GlobalResponse with the created product bhaav book details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws JsonProcessingException  if there is an error processing JSON
     * @implNote This endpoint allows the creation of a new product bhaav book in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/product-bhaav/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/product-bhaav/create") // TODO: APP USE
    public ResponseEntity<Object> createProductBhaav(@RequestBody ProductBhaavBookDTO productBhaavBookDTO)
            throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.createProductBhaavBook(productBhaavBookDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all product bhaav book.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all product bhaav book
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint fetches all product bhaav book from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-bhaav/get-all}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-bhaav/get-all")
    public ResponseEntity<Object> getAll() throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllProductBhaavBook());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all parameters for direct dispatch of product bhaav.
     *
     * @return ResponseEntity containing a GlobalResponse with the parameters for direct dispatch
     * @implNote This endpoint fetches all parameters required for direct dispatch of product bhaav.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-bhaav-direct/get-params}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-bhaav-direct/get-params") // TODO: APP USE
    public ResponseEntity<Object> getAllParamsForDirectDispatch() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getDirectSalesParams());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a direct dispatch for product bhaav.
     *
     * @param purchaseOrderInformationDTO the DTO containing details for the purchase order information
     * @return ResponseEntity containing a GlobalResponse with the created direct dispatch details
     * @implNote This endpoint allows the creation of a direct dispatch for product bhaav.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/product-bhaav/direct-dispatch}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @TrackFeature("SALES_DIRECT_SAUDA_CREATE")
    @PostMapping("/product-bhaav/direct-dispatch") // TODO: APP USE
    public ResponseEntity<Object> createDirectDispatch(@RequestBody PurchaseOrderInformationDTO purchaseOrderInformationDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.standardLoanSauda(purchaseOrderInformationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves purchase order information based on the provided request ID.
     *
     * @param requestId the ID of the request for which to retrieve purchase order information
     * @return ResponseEntity containing a GlobalResponse with the purchase order information
     * @throws EntityNotFoundException if no purchase order information is found for the given request ID
     * @implNote This endpoint fetches purchase order information based on the provided request ID.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-bhaav/get-po-form?request-id={requestId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-bhaav/get-po-form") // TODO: APP USE
    public ResponseEntity<Object> createDirectDispatch(@RequestParam(name = "request-id") Long requestId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getPurchaseOrderInformation(requestId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all sauda status report based on the provided date range.
     *
     * @param fromDate the start date of the report (optional when search is provided)
     * @param toDate   the end date of the report (optional when search is provided)
     * @param search   optional search keyword matched against party name, broker name, or sauda ID.
     *                 When provided without dates, searches across all records regardless of date.
     * @return ResponseEntity containing a GlobalResponse with the sauda status report
     * @implNote This endpoint fetches all sauda status report based on the provided date range,
     *           with optional filtering by party name, broker name, or sauda ID.
     *           When only {@code search} is provided (no dates), results are not date-filtered.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/sauda-status/report?fromDate={fromDate}&toDate={toDate}&search={search}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/sauda-status/report") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllSaudaStatusReport(@RequestParam(name = "fromDate", required = false) LocalDateTime fromDate,
                                                          @RequestParam(name = "toDate", required = false) LocalDateTime toDate,
                                                          @RequestParam(name = "search", required = false) String search,
                                                          @RequestParam(name = "millId", required = false) Long millId,
                                                          @RequestParam(name = "order", required = false, defaultValue = "DESC") String order,
                                                          @RequestParam(name = "hidden", required = false, defaultValue = "false") boolean hidden) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.saudaStatusReport(fromDate, toDate, search, hidden, millId, order));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Swaps the product sauda for to exMill.
     *
     * @param id            the ID of the product sauda to be swapped
     * @param freightAmount the freight amount for the swap
     * @return ResponseEntity containing a GlobalResponse with the swapped operation details
     * @throws InvalidArgumentException if the provided ID or freight amount is invalid
     * @throws EntityNotFoundException  if the product sauda with the specified ID is not found
     * @implNote This endpoint allows swapping a product sauda for to exMill based on the provided ID and freight amount.
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatch/product-bhaav/dispatch/for-to-exMill?id={id}&freightAmount={freightAmount}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @TrackFeature("SALES_FOR_TO_EXMILL_SWAP")
    @PutMapping("/product-bhaav/dispatch/for-to-exMill") // TODO: APP USE
    public ResponseEntity<Object> forToExMill(@RequestParam(name = "id", required = false) Long id,
                                              @RequestParam(name = "freightAmount") BigDecimal freightAmount) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (id == null && freightAmount == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        } else {
            response.setData(productSaudaService.swapForToExMill(id, freightAmount));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Undoes the swap for to exMill operation.
     *
     * @param id       the ID of the product sauda to be undone
     * @param regionId (optional) the region entity ID used to resolve the new freight amount.
     *                 When provided, freight on each product and on the purchase order is
     *                 recalculated using the freight configured for that region.
     *                 When omitted, freight values are restored directly from the saved log.
     * @return ResponseEntity containing a GlobalResponse with the undone operation details
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if the product sauda with the specified ID is not found
     * @implNote This endpoint allows undoing the swap for to exMill operation based on the provided ID.
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatch/product-bhaav/dispatch/undo-for-to-exMill?id={id}&regionId={regionId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @TrackFeature("SALES_FOR_TO_EXMILL_SWAP_UNDO")
    @PutMapping("/product-bhaav/dispatch/undo-for-to-exMill") // TODO: APP USE
    public ResponseEntity<Object> undoForToExMill(@RequestParam(name = "id", required = false) Long id,
                                                  @RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.undoSwapForToExMill(id, regionId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Processes the callback URL for sales sauda.
     *
     * @param productBhaavBookDTO the DTO containing details for the sales sauda to be processed
     * @return ResponseEntity containing a GlobalResponse with the processed sales sauda details
     * @throws EntityNotFoundException if the product sauda with the specified ID is not found
     * @throws AppException            if an application-specific error occurs
     * @implNote This endpoint allows processing of sales sauda requests from suppliers.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/process}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/process")
    public ResponseEntity<Object> callBackUrl(@RequestBody SalesCallbackRequest productBhaavBookDTO) throws EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.requestFromSupplier(productBhaavBookDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all product sauda request based on the provided request date.
     *
     * @param requestDate the date for which to retrieve the request (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of all product sauda request
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint fetches all product sauda request based on the provided request date.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-request/get-all}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-request/get-all") // TODO: APP USE
    public ResponseEntity<Object> collectAllRequest(
            @RequestParam(name = "requestDate") LocalDateTime requestDate,
            @RequestParam(name = "hidden", required = false, defaultValue = "false") boolean hidden) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllRequest(requestDate, hidden));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Toggle the visibility of a sales sauda across the whole application.
     * When hidden, the sauda will not appear in any listing or detail endpoint
     * for any role — including admin — unless {@code hidden=true} is passed to get-all.
     *
     * @param id     the ProductSaudaResponse database id
     * @param hidden {@code true} to hide, {@code false} to restore visibility
     * @apiNote {@code PATCH /api/v1/mill-mitra/dispatch/product-request/{id}/visibility?hidden=true}
     */
    @PatchMapping("/product-request/{id}/visibility")
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> toggleSalesSaudaVisibility(
            @PathVariable Long id,
            @RequestParam boolean hidden) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productSaudaService.toggleSalesSaudaVisibility(id, hidden));
        return ResponseEntity.ok(response);
    }

    /**
     * Returns all sales saudas that are currently hidden.
     *
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-request/hidden-list}
     */
    @GetMapping("/product-request/hidden-list")
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> getHiddenSalesSaudas() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productSaudaService.getHiddenSalesSaudas());
        return ResponseEntity.ok(response);
    }

    /**
     * Processes the sales executive request for a product sauda.
     *
     * @param productBhaavBookDTO the DTO containing details for the product sauda to be processed
     * @return ResponseEntity containing a GlobalResponse with the processed product sauda details
     * @throws EntityNotFoundException if the product sauda with the specified ID is not found
     * @implNote This endpoint allows the sales executive to process a product sauda request.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/product-request/executive-process}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/product-request/executive-process") // TODO: APP USE
    public ResponseEntity<Object> salesExecutiveProcess(@RequestBody ProductSaudaResponseDTO productBhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.salesExecutiveProcess(productBhaavBookDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all request for sales head based on the provided request date.
     *
     * @param requestDate the date for which to retrieve the request (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of all request for sales head
     * @implNote This endpoint fetches all request for sales head based on the provided request date.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-request/sales-head/get-all}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-request/sales-head/get-all") // TODO: APP USE
    public ResponseEntity<Object> collectAllRequestForSalesHead(@RequestParam(name = "requestDate") LocalDateTime requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllRequestForSalesHead(requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all request for sales head report based on the provided request date.
     *
     * @param requestDate the date for which to retrieve the report (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of all request for sales head report
     * @implNote This endpoint fetches all request for sales head report based on the provided request date.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/product-request/report-list}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product-request/report-list") // TODO: APP USE
    public ResponseEntity<Object> getAllRequestForSalesHeadReport(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllStatusReportList(requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Processes the sales head request for a product sauda.
     *
     * @param productBhaavBookDTO the DTO containing details for the product sauda to be processed
     * @return ResponseEntity containing a GlobalResponse with the processed product sauda details
     * @throws EntityNotFoundException if the product sauda with the specified ID is not found
     * @implNote This endpoint allows the sales head to process a product sauda request.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/product-request/sales-head/process}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/product-request/sales-head/process") // TODO: APP USE
    public ResponseEntity<Object> salesHeadProcess(@RequestBody ProductSaudaResponseDTO productBhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.salesHeadProcess(productBhaavBookDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all committed sauda for sales based on the provided broker and customer IDs.
     *
     * @param brokerId   the ID of the broker (optional)
     * @param customerId the ID of the customer (optional)
     * @param location   caller context hint, e.g. {@code DISPATCH_SUPERVISOR} (optional, reserved)
     * @return ResponseEntity containing a GlobalResponse with the list of committed sauda
     * @implNote This endpoint fetches all committed sauda for sales based on the provided broker and customer IDs.
     * Each result includes the {@code openSauda} flag and {@code totalQuantity} when the sauda is an open sauda.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/commit-sauda/get-commit-sauda}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/commit-sauda/get-commit-sauda") // TODO: APP USE
    public ResponseEntity<Object> getAllCommitSauda(@RequestParam(name = "brokerId", required = false) Long brokerId,
                                                    @RequestParam(name = "customerId", required = false) Long customerId,
                                                    @RequestParam(name = "location", required = false) String location) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllCommitedSauda(new SuppliersId(brokerId, customerId)));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all pending sauda for sales based on the provided mill IDs and request date,
     * with support for pagination and searching by party name, broker name, or sauda ID.
     *
     * @param millIds     the list of mill IDs (optional)
     * @param requestDate the date for which to retrieve pending sauda
     * @param location    optional context hint; dispatch quantity defaults to BAG.
     *                    Pass {@code QUINTAL} or {@code SAUDA_OUTSTANDING} for quintal-first product units.
     *                    When {@code DELIVERY_CHALLAN} and the sauda is an open sauda, the product list is
     *                    expanded to contain all available products along with their unit rates ({@code saudaAmount}).
     * @param page        zero-based page number (default 0)
     * @param size        number of items per page (default 20)
     * @param search      optional search keyword matched against party name, broker name, or sauda ID
     * @return ResponseEntity containing a GlobalResponse with paginated pending sauda
     * @throws JsonProcessingException if there is an error processing JSON data
     * @apiNote {@code GET /api/v1/mill-mitra/dispatch/get-pending-sauda}
     * @author SUNIT MAL
     * @since 21-07-25
     */
     @GetMapping("/get-pending-sauda") // TODO : ADMIN USE
     public ResponseEntity<Object> getAllPendingSauda(@RequestParam(name = "millId", required = false) Long millIds,
                                                      @RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate,
                                                      @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
                                                      @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
                                                      @RequestParam(name = "location", required = false) String location,
                                                      @RequestParam(name = "page", defaultValue = "0") int page,
                                                      @RequestParam(name = "size", defaultValue = "20") int size,
                                                      @RequestParam(name = "search", required = false) String search,
                                                      @RequestParam(name = "order", required = false, defaultValue = "DESC") String order,
                                                      @RequestParam(name = "hidden", required = false, defaultValue = "false") boolean hidden) throws JsonProcessingException {
          GlobalResponse<Object> response = new GlobalResponse<>();
          LocalDateTime requestDateTime;
          if (Objects.nonNull(fromDate) && Objects.nonNull(toDate)) {
              requestDateTime = fromDate;
          } else if (Objects.nonNull(requestDate)) {
              requestDateTime = requestDate.atStartOfDay();
          } else {
              requestDateTime = LocalDateTime.now().with(LocalTime.MIN);
          }
          response.setData(productSaudaService.getSalesPendingSauda(
                  Objects.isNull(millIds) ? List.of() : List.of(millIds),
                  requestDateTime,
                  fromDate,
                  toDate,
                  location,
                  page,
                  size,
                  search,
                  hidden,
                  order
          ));
          response.setStatus(HttpStatus.OK.value());
          response.setMessage(massagesUtil.languageProcess("global.success.message", null));
          return new ResponseEntity<>(response, HttpStatus.OK);
      }

    /**
     * Retrieves negotiation information for WhatsApp based on the provided requirement ID and mobile number.
     *
     * @param negotiationInfoItem the item containing requirement ID and mobile number
     * @return ResponseEntity containing the negotiation information for WhatsApp
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no negotiation information is found for the given requirement ID and mobile number
     * @implNote This endpoint fetches negotiation information for WhatsApp based on the provided requirement ID and mobile number.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/get-negotiation/whatsapp}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    /**
     * Retrieves negotiation information for WhatsApp based on the provided requirement ID and mobile number.
     * Response follows the MillMitra ↔ BotPe Integration Flow Document structure.
     * All original data is preserved in the {@code data} field.
     */
    @PostMapping("/get-negotiation/whatsapp")
    public ResponseEntity<Object> negotiationInformationForWhatsApp(@RequestBody NegotiationInfoItem negotiationInfoItem) throws InvalidArgumentException, EntityNotFoundException {
        var info = productSaudaService.getWhatsAppNegotiationInformation(negotiationInfoItem.requirement_id(), negotiationInfoItem.mobile_number());
        long expiry = ZonedDateTime.of(LocalDate.now(), LocalTime.of(17, 0), ZoneId.of("Asia/Kolkata")).toEpochSecond();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("negotiationId", info.negotiationId());
        data.put("bhaav", info.bhaav());
        data.put("negotiatedBhaav", info.negotiatedBhaav());
        BotPeCallbackResponse response = new BotPeCallbackResponse(
                negotiationInfoItem.requirement_id(),
                new BotPeCallbackResponse.UserInfo("", negotiationInfoItem.mobile_number()),
                "negotiation",
                List.of("price"),
                5.0,
                expiry,
                null,
                data
        );
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves initial product information for WhatsApp based on the provided WhatsApp number.
     * Response follows the MillMitra ↔ BotPe Integration Flow Document structure.
     * All original data (total_products, date, products) is preserved in the {@code data} field.
     */
    @GetMapping("/get-init/whatsapp")
    public ResponseEntity<Object> initialInformationForWhatsApp(@RequestHeader("wa") String whatsappNumber) throws InvalidArgumentException {
        var info = productSaudaService.getWhatsAppInitialInformation(whatsappNumber);
        long expiry = ZonedDateTime.of(LocalDate.now(), LocalTime.of(17, 0), ZoneId.of("Asia/Kolkata")).toEpochSecond();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total_products", info.total_products());
        data.put("date", info.date());
        data.put("id", info.id());
        data.put("products", info.products());
        BotPeCallbackResponse response = new BotPeCallbackResponse(
                info.id(),
                new BotPeCallbackResponse.UserInfo("", whatsappNumber),
                "sale",
                List.of("product_id", "price", "quantity", "delivery_type"),
                5.0,
                expiry,
                null,
                data
        );
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves product information for WhatsApp based on the provided product IDs.
     *
     * @param productInformationItem the item containing product IDs
     * @return ResponseEntity containing the product information for WhatsApp
     * @implNote This endpoint fetches product information for WhatsApp based on the provided product IDs.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/get-product-info/whatsapp}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/get-product-info/whatsapp")
    public ResponseEntity<Object> productInformationForWhatsApp(@RequestBody ProductInformationItem productInformationItem) {
        return new ResponseEntity<>(productSaudaService.getWhatsAppProductInformation(productInformationItem.product_ids()), HttpStatus.OK);
    }

    /**
     * Updates only the billing-related fields of a Purchase Order Information record.
     * All other sauda data (party details, products, delivery type, dates, etc.) remains untouched.
     *
     * <p>Partial updates are supported: any field left {@code null} in the request body keeps its
     * existing value in the database.</p>
     *
     * @param id      path variable – the {@code PurchaseOrderInformation} entity ID
     * @param request JSON body containing only the billing fields to update:
     *                {@code billingAmount}, {@code freightAmount}, {@code additionalAmount},
     *                {@code discount}, {@code discountUnit}, {@code GST}, {@code totalAmount}
     * @return ResponseEntity containing a {@link GlobalResponse} with the updated
     *         {@link PurchaseOrderInformationDTO}
     * @throws EntityNotFoundException if no active record exists for the given {@code id}
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/billing-edit}
     * @author SUNIT MAL
     * @since 12-04-26
     */
    @TrackFeature("SALES_BILLING_EDIT")
    @PutMapping("/purchase-order/{id}/billing-edit")
    public ResponseEntity<Object> updateBillingInformation(
            @PathVariable("id") Long id,
            @RequestBody UpdateBillingInformationRequest request) throws EntityNotFoundException, ExecutionNotAllowException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.updateBillingInformation(id, request));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @TrackFeature("SALES_SAUDA_PRODUCT_EDIT")
    @PutMapping("/purchase-order/{id}/products/{saudaItemId}/edit")
    public ResponseEntity<Object> updateSaudaProduct(
            @PathVariable("id") Long purchaseOrderId,
            @PathVariable("saudaItemId") Long saudaItemId,
            @RequestBody UpdateSaudaProductRequest request) throws EntityNotFoundException, ExecutionNotAllowException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.updateSaudaProduct(purchaseOrderId, saudaItemId, request));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @TrackFeature("SALES_SAUDA_PRODUCT_REMOVE")
    @PutMapping("/purchase-order/{id}/products/{saudaItemId}/remove")
    public ResponseEntity<Object> removeSaudaProduct(
            @PathVariable("id") Long purchaseOrderId,
            @PathVariable("saudaItemId") Long saudaItemId) throws EntityNotFoundException, ExecutionNotAllowException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.removeSaudaProduct(purchaseOrderId, saudaItemId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Full header-level edit of a Direct Sales Sauda.
     *
     * <p>Updates any combination of party details, logistical fields, PO identification
     * and billing amounts in a single request.  Only non-{@code null} fields are applied;
     * omitting a field leaves the existing database value unchanged.
     *
     * @param id      path variable – the {@code PurchaseOrderInformation} entity ID
     * @param request JSON body containing the fields to update (all optional)
     * @return ResponseEntity containing a {@link GlobalResponse} with the updated
     *         {@link PurchaseOrderInformationDTO}
     * @throws EntityNotFoundException if no active record exists for the given {@code id}
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit}
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @TrackFeature("SALES_DIRECT_SAUDA_EDIT")
    @PutMapping("/purchase-order/{id}/edit")
    public ResponseEntity<Object> editDirectSauda(
            @PathVariable("id") Long id,
            @RequestBody EditDirectSaudaRequest request) throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.editDirectSauda(id, request));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Appends a new product line to an existing Direct Sales Sauda.
     *
     * <p>Pricing defaults (Ex-Mill unit price) and freight zeroing (EX_MILL delivery type)
     * follow the same rules as the original sauda creation endpoint.
     *
     * @param id      path variable – the {@code PurchaseOrderInformation} entity ID
     * @param product JSON body – product ID, quantity (bag or quintal), unit price,
     *                freight and additional charge
     * @return ResponseEntity containing a {@link GlobalResponse} with the updated
     *         {@link PurchaseOrderInformationDTO} including the newly added product line
     * @throws EntityNotFoundException  if no active record exists for the given {@code id}
     * @apiNote {@code POST /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/add}
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @TrackFeature("SALES_SAUDA_PRODUCT_ADD")
    @PostMapping("/purchase-order/{id}/products/add")
    public ResponseEntity<Object> addSaudaProduct(
            @PathVariable("id") Long id,
            @RequestBody DirectProductRequest product) throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.addSaudaProduct(id, product));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Cancels a sales sauda.
     *
     * @param product_sauda_id the ID of the product sauda to be cancelled
     * @return ResponseEntity containing the result of the cancellation operation
     * @throws EntityNotFoundException if the product sauda with the specified ID is not found
     * @implNote This endpoint allows the cancellation of a sales sauda based on the provided ID.
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatch/sauda/close?product_sauda_id={product_sauda_id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/sauda/close")
    @TrackFeature("SALES_SAUDA_CANCEL") // TODO: APP USE
    public ResponseEntity<Object> productSaudaCancel(@RequestParam(name = "product_sauda_id") Long product_sauda_id) throws EntityNotFoundException {
        return new ResponseEntity<>(productSaudaService.cancelSalesSauda(product_sauda_id), HttpStatus.OK);
    }

    public record NegotiationInfoItem(
            String requirement_id,
            String mobile_number
    ) {
    }

    public record ProductInformationItem(
            String requirement_id,
            List<Long> product_ids
    ) {
    }
}
