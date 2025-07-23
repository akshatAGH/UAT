/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.records.SalesCallbackRequest;
import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sale.ProductSaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/dispatch")
public class ProductBhaavBookController {

    @Autowired
    private ProductSaudaService productSaudaService;

    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/product-bhaav/create")
    public ResponseEntity<Object> createProductBhaav(@RequestBody ProductBhaavBookDTO productBhaavBookDTO)
            throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.createProductBhaavBook(productBhaavBookDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/product-bhaav/get-all")
    public ResponseEntity<Object> getAll() throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllProductBhaavBook());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/product-bhaav-direct/get-params")
    public ResponseEntity<Object> getAllParamsForDirectDispatch() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getDirectSalesParams());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/product-bhaav/direct-dispatch")
    public ResponseEntity<Object> createDirectDispatch(@RequestBody PurchaseOrderInformationDTO purchaseOrderInformationDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.standardLoanSauda(purchaseOrderInformationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/product-bhaav/get-po-form")
    public ResponseEntity<Object> createDirectDispatch(@RequestParam(name = "request-id") Long requestId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getPurchaseOrderInformation(requestId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/sauda-status/report")
    public ResponseEntity<Object> getAllSaudaStatusReport(@RequestParam(name = "fromDate") LocalDateTime fromDate,
                                                          @RequestParam(name = "toDate") LocalDateTime toDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.saudaStatusReport(fromDate, toDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/product-bhaav/dispatch/for-to-exMill")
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

    @PutMapping("/product-bhaav/dispatch/undo-for-to-exMill")
    public ResponseEntity<Object> undoForToExMill(@RequestParam(name = "id", required = false) Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.undoSwapForToExMill(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/process")
    public ResponseEntity<Object> callBackUrl(@RequestBody SalesCallbackRequest productBhaavBookDTO) throws EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.requestFromSupplier(productBhaavBookDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/product-request/get-all")
    public ResponseEntity<Object> collectAllRequest(@RequestParam(name = "requestDate") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllRequest(requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/product-request/executive-process")
    public ResponseEntity<Object> salesExecutiveProcess(@RequestBody ProductSaudaResponseDTO productBhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.salesExecutiveProcess(productBhaavBookDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/product-request/sales-head/get-all")
    public ResponseEntity<Object> collectAllRequestForSalesHead(@RequestParam(name = "requestDate") LocalDateTime requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllRequestForSalesHead(requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/product-request/report-list")
    public ResponseEntity<Object> getAllRequestForSalesHeadReport(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllStatusReportList(requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/product-request/sales-head/process")
    public ResponseEntity<Object> salesHeadProcess(@RequestBody ProductSaudaResponseDTO productBhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.salesHeadProcess(productBhaavBookDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/commit-sauda/get-commit-sauda")
    public ResponseEntity<Object> getAllCommitSauda(@RequestParam(name = "brokerId", required = false) Long brokerId,
                                                    @RequestParam(name = "customerId", required = false) Long customerId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getAllCommitedSauda(new SuppliersId(brokerId, customerId)));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-pending-sauda")
    public ResponseEntity<Object> getAllPendingSauda(@RequestParam(name = "millId", required = false) Long millIds,
                                                     @RequestParam(name = "requestDate") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(productSaudaService.getSalesPendingSauda(Objects.isNull(millIds) ? List.of() : List.of(millIds), requestDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/get-negotiation/whatsapp")
    public ResponseEntity<Object> negotiationInformationForWhatsApp(@RequestBody NegotiationInfoItem negotiationInfoItem) throws InvalidArgumentException, EntityNotFoundException {
        return new ResponseEntity<>(productSaudaService.getWhatsAppNegotiationInformation(negotiationInfoItem.requirement_id(), negotiationInfoItem.mobile_number()), HttpStatus.OK);
    }

    @GetMapping("/get-init/whatsapp")
    public ResponseEntity<Object> initialInformationForWhatsApp(@RequestHeader("wa") String whatsappNumber) throws InvalidArgumentException, EntityNotFoundException {
//        get a header from the request and from that get whatsapp number and send to service
        return new ResponseEntity<>(productSaudaService.getWhatsAppInitialInformation(whatsappNumber), HttpStatus.OK);
    }

    @PostMapping("/get-product-info/whatsapp")
    public ResponseEntity<Object> productInformationForWhatsApp(@RequestBody ProductInformationItem productInformationItem) {
        return new ResponseEntity<>(productSaudaService.getWhatsAppProductInformation(productInformationItem.product_ids()), HttpStatus.OK);
    }

    @PutMapping("/sauda/close")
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
