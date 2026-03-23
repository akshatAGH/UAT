/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.Products;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallySalesRequest;
import com.upheadmanagment.millmitra.enums.TallyStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    @Autowired
    @Lazy
    private DispatchDeliveryRepo dispatchDeliveryRepo;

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
    @SneakyThrows
    public JsonNode tallyLedgerCollectForSales() {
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
                if (response.getBody() == null || response.getBody().get("response") == null) {
                    return super.readFromFile();
                }
                super.saveToFile(data);
                return data;
            }
        } catch (Exception e) {
            log.error("Tally fetch failed, reading from file. Error: {}", e.getMessage());
        }

        return super.readFromFile();
    }

    /**
     * Method to send sale vouchers to Tally.
     * This method sends a list of sale vouchers to Tally and returns the response.
     *
     * @param tallyPurchaseVouchers List of sale vouchers to be sent to Tally.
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

        String salesBillUrl = baseUrl + "/api/v1/tally-system/bill-ho/send-tally-request-sale";
        String salesInvoiceUrl = baseUrl + "/api/v1/tally-system/invoice-ho/send-tally-request-sale";
        sendTallyRequest(salesInvoiceVoucher, salesInvoiceUrl);
        sendTallyRequest(salesBillVoucher, salesBillUrl);
        return "Tally sale voucher sent successfully";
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
            log.error("Error during sending Tally sale voucher: {}", e.getMessage());
        }
    }

    // ── Sales Voucher Preview ────────────────────────────────────────────────

    /**
     * Builds a preview list of {@link TallySalesRequest} objects from all dispatch deliveries
     * on the given date.  No authentication context is required; this method queries directly
     * via the repository and uses the inherited {@code mapFromDispatchDeliveryEntity} mapper.
     *
     * @param date any timestamp on the target day (time component is ignored)
     * @return list of sales voucher requests ready for Tally, split by {@code isInvoice}
     */
    public List<TallySalesRequest> getSalesVoucherPreview(LocalDateTime date) {
        LocalDateTime from = date.toLocalDate().atStartOfDay();
        LocalDateTime to = date.toLocalDate().atTime(23, 59, 59);

        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndDeletedFalse(from, to)
                .stream()
                .map(entity -> mapToTallySalesRequest(mapFromDispatchDeliveryEntity(entity)))
                .toList();
    }

    /**
     * Maps a single {@link DispatchDeliveryDTO} to a {@link TallySalesRequest}.
     * <ul>
     *   <li>Products are flattened from all delivery-log entries.</li>
     *   <li>Per-product price is resolved from {@code purchaseOrderInformation.product[].unitPricePerQuintal}
     *       (set by {@code mapFromDirectDispatchEntity}), falling back to {@code productUnitPrice} for
     *       single-product saudas.</li>
     *   <li>Bag → quintal conversion uses {@code bagWeight} from the mapped product DTO.</li>
     * </ul>
     */
    private TallySalesRequest mapToTallySalesRequest(DispatchDeliveryDTO dispatch) {
        Map<Long, BigDecimal> priceByProductId = new HashMap<>();
        String brokerCode = null;
        String partyLedger = dispatch.getSenderName();

        if (dispatch.getProductSaudaResponseDTO() != null) {
            ProductSaudaResponseDTO sauda = dispatch.getProductSaudaResponseDTO();

            if (sauda.getBroker() != null) {
                brokerCode = sauda.getBroker().getTallyBrokerCode();
            }

            if (!StringUtils.hasLength(partyLedger) && sauda.getCustomer() != null) {
                partyLedger = sauda.getCustomer().getName();
            }

            // Per-product prices already populated by mapFromDirectDispatchEntity
            if (sauda.getPurchaseOrderInformation() != null
                    && sauda.getPurchaseOrderInformation().getProduct() != null) {
                sauda.getPurchaseOrderInformation().getProduct().forEach(pbm -> {
                    if (pbm.getId() != null && pbm.getProduct() != null
                            && pbm.getProduct().getUnitPricePerQuintal() != null) {
                        priceByProductId.put(pbm.getId(), pbm.getProduct().getUnitPricePerQuintal());
                    }
                });
            }

            // Single-product sauda fallback
            if (sauda.getProduct() != null && sauda.getProduct().getId() != null
                    && sauda.getProductUnitPrice() != null) {
                priceByProductId.putIfAbsent(sauda.getProduct().getId(), sauda.getProductUnitPrice());
            }
        }

        // Flatten products across all delivery-log entries
        List<Products> products = dispatch.getDeliveryLog() == null ? List.of()
                : dispatch.getDeliveryLog().stream()
                .filter(log -> log.getDispatchProducts() != null)
                .flatMap(log -> log.getDispatchProducts().stream())
                .map(dp -> buildProduct(dp, priceByProductId))
                .toList();

        String truckNumber = null;
        String transporterName = null;
        if (dispatch.getDeliveryLog() != null && !dispatch.getDeliveryLog().isEmpty()) {
            truckNumber = dispatch.getDeliveryLog().get(0).getTruckName();
            transporterName = dispatch.getDeliveryLog().get(0).getTransporterName();
        }

        return TallySalesRequest.builder()
                .date(dispatch.getCreatedAt())
                .products(products)
                .brokerCode(brokerCode)
                .partyLedger(partyLedger)
                .truckNumber(truckNumber)
                .transporterName(transporterName)
                .biltyNo(dispatch.getBiltyNo())
                .isInvoice(Boolean.TRUE.equals(dispatch.getInvoice()))
                .build();
    }

    private Products buildProduct(DispatchProductsRecordDTO dp, Map<Long, BigDecimal> priceByProductId) {
        ProductBagMappingDTO pbm = dp.getProduct();
        ProductDTO productDTO = pbm != null ? pbm.getProduct() : null;

        String productName = dp.getProductName();
        BigDecimal productPrice = priceByProductId.getOrDefault(dp.getProductId(), null);
        BigDecimal packets = dp.getQuantity();
        BigDecimal productQuantity = packets;
        String productSalesAccount = null;
        String productBhaav = productPrice != null ? productPrice.toPlainString() : null;

        if (productDTO != null) {
            String tallyName = productDTO.getTallyItemName();
            productName = StringUtils.hasLength(tallyName) ? tallyName : productDTO.getProductName();
            productSalesAccount = productDTO.getTallySalesAccountName();

            double bagWeight = productDTO.getBagWeight();
            if (bagWeight > 0 && packets != null) {
                productQuantity = packets
                        .multiply(BigDecimal.valueOf(bagWeight))
                        .divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
            }
        }

        if (!StringUtils.hasLength(productName)) {
            productName = dp.getProductName();
        }

        return Products.builder()
                .productName(productName)
                .productPrice(productPrice)
                .packets(packets)
                .productQuantity(productQuantity)
                .productGoDown(null)
                .productSalesAccount(productSalesAccount)
                .batchNumber(Objects.requireNonNullElse(dp.getId(), 0L))
                .productBhaav(productBhaav)
                .manufactureDate(null)
                .build();
    }


}