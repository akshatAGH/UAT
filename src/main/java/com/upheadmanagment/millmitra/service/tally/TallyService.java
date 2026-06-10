/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaTermDTO;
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
import java.util.List;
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
     *   <li>Party info (name, GSTIN, pincode, address, state, city) is taken from the linked Customer.</li>
     *   <li>Transport info (truck, bilty, e-way bill, distance) is taken from the delivery log and dispatch entity.</li>
     *   <li>Payment terms (dueDateDays) are resolved from the associated {@code ProductSaudaTerm}.</li>
     *   <li>Tax info (igstRate, outputTaxLedger) is sourced from the first product's GST percentage and the dispatch entity.</li>
     *   <li>Products are flattened from all delivery-log entries, enriched with HSN/GST fields from {@code ProductBagMapping}.</li>
     * </ul>
     */
    private TallySalesRequest mapToTallySalesRequest(DispatchDeliveryDTO dispatch) {
        ProductSaudaResponseDTO sauda = dispatch.getProductSaudaResponseDTO();
        String brokerCode = null;
        String partyLedger = dispatch.getSenderName();

        // Party / customer fields
        String partyName = null;
        String partyGstin = null;
        String partyPincode = null;
        String addressLine1 = null;
        String addressLine2 = null;
        String stateName = null;
        String billToPlace = null;

        if (sauda != null) {
            if (sauda.getBroker() != null) {
                brokerCode = sauda.getBroker().getTallyBrokerCode();
            }

            if (sauda.getCustomer() != null) {
                CustomerDto customer = sauda.getCustomer();

                // Prefer Tally-specific ledger name; fall back to display name
                partyName = StringUtils.hasLength(customer.getTallyPartyLedger())
                        ? customer.getTallyPartyLedger()
                        : customer.getName();

                // partyLedger follows the same Tally-first priority as partyName
                partyLedger = partyName;

                partyGstin = customer.getGstNumber();
                partyPincode = ""; // TODO : Pincode Missing
                addressLine1 = customer.getAddress();
                stateName = customer.getState();
                billToPlace = ""; // TODO : Missing this data

                // addressLine2: "STATE, MOB.- XXXXXXXXXX"
                StringBuilder adl2 = new StringBuilder();
                if (StringUtils.hasLength(customer.getState())) {
                    adl2.append(customer.getState());
                }
                if (StringUtils.hasLength(customer.getContactNumber())) {
                    if (adl2.length() > 0) adl2.append(", ");
                    adl2.append("MOB.- ").append(customer.getContactNumber());
                }
                if (adl2.length() > 0) {
                    addressLine2 = adl2.toString();
                }
            }

        }

        // Payment due days from ProductSaudaTerm
        String dueDateDays = null;
        if (dispatch.getProductSaudaResponseId() != null) {
            ProductSaudaTermDTO term = getProductSaudaTerm(dispatch.getProductSaudaResponseId());
            if (term != null && term.getPaymentDays() > 0) {
                dueDateDays = term.getPaymentDays() + " Days";
            }
        }

        // Flatten products across all delivery-log entries
        List<Products> products = dispatch.getDeliveryLog() == null ? List.of()
                : dispatch.getDeliveryLog().stream()
                .filter(log -> log.getDispatchProducts() != null)
                .flatMap(log -> log.getDispatchProducts().stream())
                .map(dp -> buildProduct(dp, sauda))
                .toList();

        // Transport fields
        String truckNumber = null;
        String transporterName = null;
        // TODO: shippedBy — no dedicated entity field exists for "shipped-by" description (e.g. "Party Self Vehicle").
        //       Currently falls back to transporterName. Add a shippedBy field to DispatchDelivery or DeliveryLog entity.
        String shippedBy = null;
        if (dispatch.getDeliveryLog() != null && !dispatch.getDeliveryLog().isEmpty()) {
            truckNumber = dispatch.getDeliveryLog().get(0).getTruckName();
            transporterName = dispatch.getDeliveryLog().get(0).getTransporterName();
            shippedBy = transporterName;
        }

        // TODO: destination — Customer entity has city and state but no district column.
        //       The full destination format "CITY, DISTRICT, STATE" cannot be composed without a district field.
        //       Add a district field to the Customer entity to complete this mapping.
        // Destination: compose from city + state (district is unavailable)
        String destination = null;
        StringBuilder dest = new StringBuilder();
        if (StringUtils.hasLength(billToPlace)) dest.append(billToPlace);
        if (StringUtils.hasLength(stateName)) {
            if (dest.length() > 0) dest.append(", ");
            dest.append(stateName);
        }
        if (dest.length() > 0) destination = dest.toString();

        // IGST rate: taken from the first dispatched product's gstPercentage
        BigDecimal igstRate = null;
        if (dispatch.getDeliveryLog() != null && !dispatch.getDeliveryLog().isEmpty()) {
            var firstLog = dispatch.getDeliveryLog().get(0);
            if (firstLog.getDispatchProducts() != null && !firstLog.getDispatchProducts().isEmpty()) {
                ProductBagMappingDTO pbm = firstLog.getDispatchProducts().get(0).getProduct();
                if (pbm != null && pbm.getGstPercentage() != null) {
                    igstRate = pbm.getGstPercentage();
                }
            }
        }

        String defaultReference = sauda != null ? sauda.getProductSaudaId() : null;
        String tallyVoucherNumber = dispatch.getTallyVoucherNumber();

        return TallySalesRequest.builder()
                .date(dispatch.getCreatedAt())
                .tallyVoucherNumber(tallyVoucherNumber)
                .reference(StringUtils.hasText(tallyVoucherNumber) ? tallyVoucherNumber : defaultReference)
                .partyName(partyName)
                .partyLedger(partyLedger)
                .partyGstin(partyGstin)
                .partyPincode(partyPincode)
                .addressLine1(addressLine1)
                .addressLine2(addressLine2)
                .stateName(stateName)
                .billToPlace(billToPlace)
                .shipToPlace(billToPlace)
                .consigneeState(stateName)
                .consigneePincode(partyPincode)
                .consigneeGstin(partyGstin)
                .truckNumber(truckNumber)
                .transporterName(transporterName)
                .shippedBy(shippedBy)
                .biltyNo(dispatch.getBiltyNo())
                .destination(destination)
                .distance("")  // TODO : Missing this data
                .ewayBillNumber("")  // TODO : Missing this data
                .dueDateDays(dueDateDays)
                .igstRate(igstRate)
                .outputTaxLedger("OUTPUT IGST")
                .brokerCode(brokerCode)
                .products(products)
                .isInvoice(Boolean.TRUE.equals(dispatch.getInvoice()))
                .build();
    }

    private Products buildProduct(DispatchProductsRecordDTO dp, ProductSaudaResponseDTO sauda) {
        ProductBagMappingDTO pbm = dp.getProduct();
        ProductDTO productDTO = pbm != null ? pbm.getProduct() : null;

        String productName = dp.getProductName();
        BigDecimal packets = dp.getQuantity();
        String productSalesAccount = null;

        BigDecimal bagWeight = pbm != null && pbm.getBagWeight() != null
                ? pbm.getBagWeight()
                : (productDTO != null && productDTO.getBagWeight() != null
                   ? BigDecimal.valueOf(productDTO.getBagWeight()) : null);
        BigDecimal noPerUnit = pbm != null && pbm.getNoPerUnit() != null
                ? pbm.getNoPerUnit() : BigDecimal.ONE;
        BigDecimal productQuantity = toQuintalsFromBags(packets, bagWeight);

        BigDecimal productPrice = resolveBhaavPerBag(productDTO, sauda, dp.getProductId(), bagWeight, noPerUnit);
        BigDecimal freightCharges = resolveFreightPerBag(productDTO, sauda, dp.getProductId(), bagWeight, noPerUnit);
        BigDecimal additionalCharges = resolveAdditionalPerBag(productDTO, sauda, dp.getProductId(), bagWeight, noPerUnit);

        BigDecimal productBhaavTotal = productPrice != null && packets != null
                ? productPrice.multiply(packets) : null;
        String productBhaav = productBhaavTotal != null ? productBhaavTotal.toPlainString() : null;

        BigDecimal gstPercentage = null;
        if (pbm != null && pbm.getGstPercentage() != null) {
            gstPercentage = pbm.getGstPercentage();
        } else if (productDTO != null && productDTO.getGstPercentage() != null) {
            gstPercentage = productDTO.getGstPercentage();
        }
        BigDecimal productGst = gstPercentage != null && productBhaavTotal != null
                ? productBhaavTotal.multiply(gstPercentage)
                .divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN)
                : null;

        if (pbm != null) {
            String tallyName = pbm.getTallyItemName();
            if (!StringUtils.hasLength(tallyName) && productDTO != null) {
                tallyName = productDTO.getTallyItemName();
            }
            productName = StringUtils.hasLength(tallyName) ? tallyName : (StringUtils.hasLength(pbm.getProductSKU()) ? pbm.getProductSKU() : (productDTO != null ? productDTO.getProductSku() : dp.getProductName()));

            productSalesAccount = pbm.getTallySalesAccountName();
            if (!StringUtils.hasLength(productSalesAccount) && productDTO != null) {
                productSalesAccount = productDTO.getTallySalesAccountName();
            }
        } else if (productDTO != null) {
            String tallyName = productDTO.getTallyItemName();
            productName = StringUtils.hasLength(tallyName) ? tallyName : productDTO.getProductSku();
            productSalesAccount = productDTO.getTallySalesAccountName();
        }

        if (!StringUtils.hasLength(productName)) {
            productName = dp.getProductName();
        }

        return Products.builder()
                .productName(productName)
                .productPrice(productPrice)
                .packets(packets)
                .productQuantity(productQuantity)
                // TODO: productGoDown — no entity field currently stores the go-down / location name.
                //       Add a goDown field to DispatchProductsRecord or DeliveryLog entity and map here.
                .productGoDown(null)
                .productSalesAccount(productSalesAccount)
                .batchNumber(Objects.requireNonNullElse(dp.getId(), 0L))
                .productBhaav(productBhaav)
                .productGst(productGst)
                .freightCharges(freightCharges)
                .additionalCharges(additionalCharges)
                // TODO: manufactureDate — no manufacture/production date is stored on any dispatch entity.
                //       Add a manufactureDate field to DispatchProductsRecord or ProductBagMapping entity and map here.
                .manufactureDate(null)
                .build();
    }

    private BigDecimal toQuintalsFromBags(BigDecimal packets, BigDecimal bagWeight) {
        if (packets == null || bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) {
            return packets;
        }
        return packets.multiply(bagWeight).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
    }

    private BigDecimal resolveBhaavPerBag(ProductDTO productDTO, ProductSaudaResponseDTO sauda,
                                          Long productId, BigDecimal bagWeight, BigDecimal noPerUnit) {
        if (productDTO != null && productDTO.getUnitPricePerBag() != null) {
            return productDTO.getUnitPricePerBag();
        }
        if (productDTO != null && productDTO.getUnitPricePerQuintal() != null
                && bagWeight != null && bagWeight.compareTo(BigDecimal.ZERO) > 0) {
            return salesSaudaHelper.getPricePerBag(
                    productDTO.getUnitPricePerQuintal(), BigDecimal.valueOf(bagWeight.doubleValue()), noPerUnit);
        }
        if (sauda != null && sauda.getProductUnitPrice() != null && matchesSaudaProduct(sauda, productId)
                && bagWeight != null && bagWeight.compareTo(BigDecimal.ZERO) > 0) {
            return salesSaudaHelper.getPricePerBag(
                    sauda.getProductUnitPrice(), BigDecimal.valueOf(bagWeight.doubleValue()), noPerUnit);
        }
        return null;
    }

    private BigDecimal resolveFreightPerBag(ProductDTO productDTO, ProductSaudaResponseDTO sauda,
                                            Long productId, BigDecimal bagWeight, BigDecimal noPerUnit) {
        if (productDTO != null && productDTO.getFreightAmount() != null) {
            return productDTO.getFreightAmount();
        }
        if (sauda != null && sauda.getFreightUnitPrice() != null && matchesSaudaProduct(sauda, productId)
                && bagWeight != null && bagWeight.compareTo(BigDecimal.ZERO) > 0) {
            return salesSaudaHelper.getPricePerBag(
                    sauda.getFreightUnitPrice(), BigDecimal.valueOf(bagWeight.doubleValue()), noPerUnit);
        }
        return null;
    }

    private BigDecimal resolveAdditionalPerBag(ProductDTO productDTO, ProductSaudaResponseDTO sauda,
                                               Long productId, BigDecimal bagWeight, BigDecimal noPerUnit) {
        if (productDTO != null && productDTO.getAdditionalAmount() != null) {
            return productDTO.getAdditionalAmount();
        }
        if (sauda != null && sauda.getAdditionalExpensivenessPrice() != null && matchesSaudaProduct(sauda, productId)
                && bagWeight != null && bagWeight.compareTo(BigDecimal.ZERO) > 0) {
            return salesSaudaHelper.getPricePerBag(
                    sauda.getAdditionalExpensivenessPrice(), BigDecimal.valueOf(bagWeight.doubleValue()), noPerUnit);
        }
        return null;
    }

    private boolean matchesSaudaProduct(ProductSaudaResponseDTO sauda, Long productId) {
        return sauda.getProduct() != null && Objects.equals(sauda.getProduct().getId(), productId);
    }

}
