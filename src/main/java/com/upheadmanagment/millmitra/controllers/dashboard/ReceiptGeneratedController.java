/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dashboard;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inward.InboundService;
import com.upheadmanagment.millmitra.service.inward.receipt.ReceiptGenerated;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * ReceiptGeneratedController
 *
 * @author SUNIT MAL
 * @since 22-10-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/receipt")
public class ReceiptGeneratedController {

    @Autowired
    private ReceiptGenerated receiptGenerated;

    @Autowired
    private InboundService inboundService;

    /**
     * Generates a payment invoice PDF for the specified inbound detail.
     *
     * @param inboundId the ID of the inbound detail for which the PDF is to be generated
     * @return ResponseEntity containing the PDF as a byte array
     * @throws EntityNotFoundException if the inbound detail is not found
     * @throws AppException            if an error occurs during PDF generation
     * @throws JsonProcessingException if an error occurs during JSON processing
     * @implNote This endpoint generates a PDF document for payment invoice based on inbound details.
     * @apiNote {@code GET /api/v1/mill-mitra/receipt/payment-invoice?inboundId={inboundId}}
     * @author SUNIT MAL
     * @since 22-10-25
     */
    @GetMapping("/payment-invoice") // TODO : ADMIN USE
    public ResponseEntity<byte[]> generatePaymentInvoice(@RequestParam Long inboundId)
            throws EntityNotFoundException, AppException, JsonProcessingException {
        // Fetch inbound details
        InboundingDTO inboundingDTO = inboundService.getInboundDetails(inboundId);

        // Generate PDF
        byte[] pdfBytes = receiptGenerated.generatePaymentAdvicePDF(inboundingDTO);

        // Set response headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("filename", "payment_invoice_" + inboundId + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    /**
     * Generates a payment invoice PDF using InboundingDTO directly from request body.
     *
     * @param inboundingDTO the inbound payment data containing all invoice information
     * @return ResponseEntity containing the PDF as a byte array
     * @throws AppException if an error occurs during PDF generation
     * @implNote This endpoint generates a PDF document for payment invoice using provided DTO.
     * @apiNote {@code POST /api/v1/mill-mitra/receipt/generate-invoice}
     * @author SUNIT MAL
     * @since 22-10-25
     */
    @PostMapping("/generate-invoice")
    public ResponseEntity<byte[]> generateInvoiceFromDTO(@RequestBody InboundingDTO inboundingDTO)
            throws AppException {
        // Generate PDF
        byte[] pdfBytes = receiptGenerated.generatePaymentAdvicePDF(inboundingDTO);

        // Set response headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("filename", "payment_invoice.pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    /**
     * Downloads a payment invoice PDF for the specified inbound detail.
     *
     * @param inboundId the ID of the inbound detail
     * @return ResponseEntity containing the PDF as a byte array with attachment disposition
     * @throws EntityNotFoundException if the inbound detail is not found
     * @throws AppException            if an error occurs during PDF generation
     * @throws JsonProcessingException if an error occurs during JSON processing
     * @implNote This endpoint generates and downloads a PDF document for payment invoice.
     * @apiNote {@code GET /api/v1/mill-mitra/receipt/download-invoice/{inboundId}}
     * @author SUNIT MAL
     * @since 22-10-25
     */
    @GetMapping("/download-invoice/{inboundId}")
    public ResponseEntity<byte[]> downloadPaymentInvoice(@PathVariable Long inboundId)
            throws EntityNotFoundException, AppException, JsonProcessingException {
        // Fetch inbound details
        InboundingDTO inboundingDTO = inboundService.getInboundDetails(inboundId);

        // Generate PDF
        byte[] pdfBytes = receiptGenerated.generatePaymentAdvicePDF(inboundingDTO);

        // Set response headers for download
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "payment_invoice_INV_" + inboundId + ".pdf");
        headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
