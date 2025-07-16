/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.dto.tally.TallySalesRequest;
import com.upheadmanagment.millmitra.enums.TallyStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.InboundDetailsRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Service class for Tally operations.
 * This class contains methods to interact with Tally software.
 * It is responsible for sending requests to Tally and processing responses.
 */
@Slf4j
@Service
public class TallyService extends BaseService {

    private final String baseUrl = "http://4.213.183.184:52454";
//    private final String baseUrl = "http://104.211.115.9:52454";

    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;

    /**
     * Method to check the handshake with Tally.
     * This method sends a request to Tally and returns the response.
     *
     * @return boolean indicating the success of the handshake check.
     */
    public boolean handShakingCheck() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        String handShakeUrl = baseUrl + "/api/v1/tally-system/handshake/run";
        try {
            ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(handShakeUrl, HttpMethod.GET, requestEntity, JsonNode.class);
            if (responseEntity.getStatusCode().is2xxSuccessful()) {
                return true;
            } else {
                log.error("Tally handshake failed with status code: {}", responseEntity.getStatusCode());
                return false;
            }
        } catch (Exception e) {
            log.error("Error during Tally handshake: {}", e.getMessage());
            return false;
        }
    }

    // Purchase Voucher Methods

    /**
     * Method to send purchase vouchers to Tally.
     * This method sends a list of purchase vouchers to Tally and returns the response.
     *
     * @param tallyPurchaseVouchers List of purchase vouchers to be sent to Tally.
     * @return String indicating the result of the operation.
     */
    @SneakyThrows
    public String tallyPurchaseVoucherUp(List<TallyPurchaseVoucher> tallyPurchaseVouchers) {
        if (!handShakingCheck()) {
            throw new AppException("Tally Handshake failed");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<TallyPurchaseVoucher>> requestEntity = new HttpEntity<>(tallyPurchaseVouchers, headers);
        String purchaseVoucherUpUrl = baseUrl + "/api/v1/tally-system/send-tally-request-purchase";
        try {
            log.info("Tally purchaseVoucherUpUrl: {}", purchaseVoucherUpUrl);
            log.info("Tally purchaseVoucherUp request: {}", Objects.isNull(requestEntity.getBody()) ? "Object is null" : requestEntity.getBody().toString());
            ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(purchaseVoucherUpUrl, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info(Objects.isNull(responseEntity.getBody())
                    ? responseEntity.getStatusCode().toString()
                    : Objects.requireNonNullElse(responseEntity.getBody().asText(), "No response body"));

            if (responseEntity.getStatusCode().is2xxSuccessful()) {
                return "Tally purchase voucher sent successfully";
            } else {
                return "Failed to send Tally purchase voucher";
            }
        } catch (Exception e) {
            log.error("Error during sending Tally purchase voucher: {}", e.getMessage());
            return "Failed to send Tally purchase voucher";
        }
    }

    /**
     * tallyLedgerCollect - Collects ledger data from Tally.
     * <p>
     * Logic: Verifies the handshake, sends a GET request to fetch ledger data, and returns the response.
     *
     * @return JsonNode containing the ledger data or null if the request fails.
     */
    @SneakyThrows
    public JsonNode tallyLedgerCollectForPurchase() {
        if (!handShakingCheck()) {
            throw new AppException("Tally Handshake failed");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<TallyPurchaseVoucher>> requestEntity = new HttpEntity<>(headers);
        String purchaseVoucherUpUrl = baseUrl + "/api/v1/tally-system/ledger/fetch-all?parent-name=Sundry Creditors";
        try {
            ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(purchaseVoucherUpUrl, HttpMethod.GET, requestEntity, JsonNode.class);
            if (responseEntity.getStatusCode().is2xxSuccessful()) {
                return responseEntity.getBody();
            } else {
                return null;
            }
        } catch (Exception e) {
            log.error("Error during sending Tally ledger collect: {}", e.getMessage());
            return null;
        }
    }

    /**
     * tallyPurchaseFeedbackCollect - Updates feedback for a purchase voucher.
     * <p>
     * Logic: Finds the inbound details by ID, updates the Tally status based on feedback, and saves the changes.
     *
     * @param id       The ID of the inbound details to update.
     * @param feedback Boolean indicating whether the upload was successful.
     */
    public void tallyPurchaseFeedbackCollect(Long id, boolean feedback) {
        inboundDetailsRepo.findById(id).ifPresent(details -> {
            details.setTallyStatus(feedback ? TallyStatus.UPLOAD_SUCCESSFUL : TallyStatus.UPLOAD_FAILED);
            inboundDetailsRepo.save(details);
        });
    }

    // Sales Voucher Methods

    /**
     * tallyLedgerCollect - Collects ledger data from Tally.
     * <p>
     * Logic: Verifies the handshake, sends a GET request to fetch ledger data, and returns the response.
     *
     * @return JsonNode containing the ledger data or null if the request fails.
     */
    @Async
    @SneakyThrows
    public CompletableFuture<JsonNode> tallyLedgerCollectForSales() {
        if (!handShakingCheck()) {
            throw new AppException("Tally Handshake failed");
        }

        String url = baseUrl + "/api/v1/tally-system/ledger/fetch-all?parent-name=Sundry Creditors";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.GET, requestEntity, JsonNode.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                JsonNode data = response.getBody();
                if(response.getBody().get("response") == null){
                    return CompletableFuture.completedFuture(super.readFromFile("purchase-ledger.json"));
                }
                super.saveToFile("purchase-ledger.json", data);
                return CompletableFuture.completedFuture(data);
            }
        } catch (Exception e) {
            log.error("Tally fetch failed, reading from file. Error: {}", e.getMessage());
        }

        return CompletableFuture.completedFuture(super.readFromFile("purchase-ledger.json"));
    }

    /**
     * Method to send sales vouchers to Tally.
     * This method sends a list of sales vouchers to Tally and returns the response.
     *
     * @param tallyPurchaseVouchers List of sales vouchers to be sent to Tally.
     * @return String indicating the result of the operation.
     */
    @SneakyThrows
    public String tallySalesVoucherUp(List<TallySalesRequest> tallyPurchaseVouchers) {
        if (!handShakingCheck()) {
            throw new AppException("Tally Handshake failed");
        }

        List<TallySalesRequest> salesInvoiceVoucher = tallyPurchaseVouchers.stream()
                .filter(TallySalesRequest::isInvoice)
                .toList();

        List<TallySalesRequest> salesBillVoucher = tallyPurchaseVouchers.stream()
                .filter(voucher -> !voucher.isInvoice())
                .toList();

        String salesBillUrl = baseUrl + "/api/v1/tally-system/bill-ho/send-tally-request-sales";
        String salesInvoiceUrl = baseUrl + "/api/v1/tally-system/invoice-ho/send-tally-request-sales";
        sendTallyRequest(salesInvoiceVoucher, salesInvoiceUrl);
        sendTallyRequest(salesBillVoucher, salesBillUrl);
        return "Tally sales voucher sent successfully";
    }

    @Async
    public void sendTallyRequest(List<TallySalesRequest> requestBody, String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<TallySalesRequest>> requestEntity = new HttpEntity<>(requestBody, headers);
        try {
            log.info("Tally salesBillUrl: {}", url);
            log.info("Tally salesVoucherUp request: {}", Objects.isNull(requestEntity.getBody()) ? "Object is null" : requestEntity.getBody().toString());
            ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info(Objects.isNull(responseEntity.getBody())
                    ? responseEntity.getStatusCode().toString()
                    : Objects.requireNonNullElse(responseEntity.getBody().asText(), "No response body"));

            if (!responseEntity.getStatusCode().is2xxSuccessful()) {
                log.error("Failed to send Tally request: {}", responseEntity.getBody());
            }
        } catch (Exception e) {
            log.error("Error during sending Tally sales voucher: {}", e.getMessage());
        }
    }
    
}