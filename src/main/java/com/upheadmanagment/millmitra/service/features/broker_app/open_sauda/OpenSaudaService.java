/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.OpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.OpenSalesSauda;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransportRequest;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.sales.Region;
import com.upheadmanagment.millmitra.enums.TransportSaudaType;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.DispatchType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.DirectSaudaProductRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.OpenSalesSaudaRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.PurchaseOrderInformationRepo;
import com.upheadmanagment.millmitra.service.dispatch.DispatchDeliveryService;
import com.upheadmanagment.millmitra.service.inventory.StockManagementService;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.notification.NotificationServiceSales;
import com.upheadmanagment.millmitra.service.sauda.sales.ProductSaudaTermService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * OpenSauda
 *
 * @author SUNIT MAL
 * @since 21-01-26
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OpenSaudaService extends BrokerAppBaseService {

    private final OpenSalesSaudaRepo openSalesSaudaRepo;
    private final ProductSaudaTermService productSaudaTermService;
    private final SalesSaudaHelper salesSaudaHelper;
    private final FirebaseService firebaseService;
    private final NotificationServiceSales notificationServiceSales;
    private final DispatchDeliveryService dispatchDeliveryService;
    private final ProductSaudaResponseRepo productSaudaResponseRepo;
    private final PurchaseOrderInformationRepo purchaseOrderInformationRepo;
    private final DirectSaudaProductRepo directSaudaProductRepo;
    private final MassagesUtil massagesUtil;
    private final DispatchDeliveryRepo dispatchDeliveryRepo;
    private final StockManagementService stockManagementService;

    /**
     * dispatch - Processes a dispatch request for Open Sauda.
     * Logic: Delegates to DispatchDeliveryService which creates DispatchProductsRecord entries.
     * Outstanding quantities are computed dynamically by subTrackDeliveredQuantity (in
     * ProductSaudaService) from those records, so we must NOT also decrement
     * DirectSaudaProduct.productQuantityPerBag here – doing both caused double-subtraction
     * in the Sauda Outstanding Report.
     *
     * @param dispatchDeliveryDTO The DTO containing details of the dispatch.
     * @return The created DispatchDeliveryDTO.
     */
    @Transactional
    public DispatchDeliveryDTO dispatch(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        return createDispatchDelivery(dispatchDeliveryDTO);
    }

    /**
     * directDispatch - Processes a direct dispatch request.
     * Logic: Saves the Purchase Order Information and related entities, and sends notifications.
     */
    @Transactional
    public PurchaseOrderInformationDTO standardLoanSauda(OpenSaudaRequest openSaudaRequest) {
        PurchaseOrderInformationDTO purchaseOrderInformationDTO = modelMapper.map(openSaudaRequest, PurchaseOrderInformationDTO.class);
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        log.info("Direct Dispatch Information region: {}", purchaseOrderInformationDTO.getRegion());
        if (purchaseOrderInformationDTO.getBrokerId() != null && purchaseOrderInformationDTO.getBrokerId() <= 0L) {
            purchaseOrderInformationDTO.setBrokerId(null);
        }
        if (purchaseOrderInformationDTO.getCustomerId() != null && purchaseOrderInformationDTO.getCustomerId() <= 0L) {
            purchaseOrderInformationDTO.setCustomerId(null);
        }
        PurchaseOrderInformation purchaseOrderInformation = modelMapper.map(purchaseOrderInformationDTO, PurchaseOrderInformation.class);
        purchaseOrderInformation.setExpectedDeliveryDate(purchaseOrderInformationDTO.getExpectedDeliveryDate().toLocalDate().atTime(23, 59, 59));
        purchaseOrderInformation.setSaudaExpiry(purchaseOrderInformationDTO.getSaudaExpiry().toLocalDate().atTime(23, 59, 59));

        // Auto-generate PO number if not provided by the user
        if (!org.springframework.util.StringUtils.hasText(purchaseOrderInformation.getPurchaseOrderNumber())) {
            java.util.List<String> existingPoNumbers = purchaseOrderInformationRepo.findAllPoNumbersWhichAreNotNull();
            purchaseOrderInformation.setPurchaseOrderNumber(salesSaudaHelper.generatePoNumber(existingPoNumbers));
        }

        ProductSaudaResponse saveProductSaudaResponse = this.saveProductSaudaResponse(purchaseOrderInformationDTO);
        purchaseOrderInformation.setProductSaudaResponseId(saveProductSaudaResponse.getId());
        PurchaseOrderInformation savepurchaseOrderInformation = purchaseOrderInformationRepo.save(purchaseOrderInformation);
        purchaseOrderInformationDTO.getProductRequests().forEach(
                product -> {
                    BigDecimal valuePerQuintal;
                    BigDecimal valuePerBag;
                    String type;
                    ProductBagMapping pbm = super.productBagMappingRepo.findById(product.id()).orElse(null);
                    BigDecimal bw  = (pbm != null && pbm.getBagWeight()  != null) ? BigDecimal.valueOf(pbm.getBagWeight())  : BigDecimal.ONE;
                    BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

                    if (product.quantityPerUnit() == null && product.quantityPerBag() == null) {
                        valuePerQuintal = null;
                        valuePerBag = null;
                        type = openSaudaRequest.getType();
                    } else if (product.quantityPerBag() != null) {
                        valuePerQuintal = salesSaudaHelper.getQuintalValueFromBag(product.quantityPerBag(), bw, npu);
                        valuePerBag = product.quantityPerBag();
                        type = "BAG";
                    } else {
                        valuePerQuintal = product.quantityPerUnit();
                        valuePerBag = salesSaudaHelper.getBagValueFromQuintal(product.quantityPerUnit(), bw, npu);
                        type = "QUINTAL";
                    }

                    DirectSaudaProduct directSaudaProduct = DirectSaudaProduct.builder()
                            .productId(product.id())
                            .outsourceMainProductId(product.outsourceMainProductId())
                            .productQuantityPerQuintal(valuePerQuintal)
                            .productQuantityPerBag(valuePerBag)
                            .unitPricePerQuintal(Objects.requireNonNullElseGet(product.productUnitPrice(), () -> {
                                List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(product.id(), authUserDetails.getMills());
                                return exMillPrices.stream()
                                        .map(ExMillPrice::getUnitPricePerQuintal)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                                        .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN);
                            }))
                            .type(type)
                            .purchaseOrderInformationId(savepurchaseOrderInformation)
                            .build();

                    if (purchaseOrderInformationDTO.getDeliveryType().equals(DeliveryType.EX_MILL)) {
                        directSaudaProduct.setFreightAmount(BigDecimal.ZERO);
                        directSaudaProduct.setAdditionalAmount(BigDecimal.ZERO);
                    } else {
                        directSaudaProduct.setFreightAmount(product.freightAmount());
                        directSaudaProduct.setAdditionalAmount(product.additionalAmount());
                    }

                    directSaudaProductRepo.save(directSaudaProduct);
                }
        );
        purchaseOrderInformationDTO.getSaudaTerm().setProductSaudaResponseId(saveProductSaudaResponse.getId());
        productSaudaTermService.createProductSaudaTerm(purchaseOrderInformationDTO.getSaudaTerm());
        SuppliersId suppliersId = new SuppliersId(purchaseOrderInformationDTO.getBrokerId(), purchaseOrderInformationDTO.getCustomerId());

        if (purchaseOrderInformationDTO.getDeliveryType().equals(DeliveryType.FOR)) {
            transportRequestRepo.save(TransportRequest.builder()
                    .regionId(purchaseOrderInformationDTO.getRegionId())
                    .productIds(List.of())
                    .status(ResponseStatus.PENDING)
                    .type(TransportSaudaType.INITIAL)
                    .productSaudaResponseId(saveProductSaudaResponse.getId())
                    .build());
        }

        PurchaseOrderInformationDTO responseDto = this.mapFromDirectDispatchEntity(savepurchaseOrderInformation);
        ProductSaudaResponseDTO data = this.mapFromProductSaudaResponseEntity(saveProductSaudaResponse);
        openSalesSaudaRepo.save(
                OpenSalesSauda.builder()
                        .totalQuantity(openSaudaRequest.getTotalQuantity())
                        .purchaseOrderInformationId(responseDto.getId())
                        .type(responseDto.getType())
                        .build()
        );
        sendCreateSalesSaudaNotification(responseDto, data, responseDto.getDeliveryType());
        notificationServiceSales.sendDirectApproveNotification(suppliersId, responseDto);
        return responseDto;
    }

    /**
     * saveProductSaudaResponse - Saves a Product Sauda Response.
     * Logic: Generates a unique Sauda ID, maps the DTO to an entity, and saves it in the repository.
     *
     * @param purchaseOrderInformationDTO The DTO containing details of the Purchase Order Information.
     * @return The saved ProductSaudaResponse entity.
     */
    @Transactional
    protected ProductSaudaResponse saveProductSaudaResponse(PurchaseOrderInformationDTO purchaseOrderInformationDTO) {
        List<String> saudaIds = productSaudaResponseRepo.findAllSaudaIdsWhichAreNotNull();

        ProductSaudaResponse productSaudaResponse = ProductSaudaResponse.builder()
                .brokerId(purchaseOrderInformationDTO.getBrokerId())
                .customerId(purchaseOrderInformationDTO.getCustomerId())
                .millIds(userAuthProvider.getUserDetails().getMills())
                .regionId(purchaseOrderInformationDTO.getRegionId())
                .directDispatch(true)
                .officerStatus(ProductResponse.SCHEDULED)
                .supplierStatus(ProductResponse.ACCEPT)
                .productBhaavBookId(null)
                .deliveryType(purchaseOrderInformationDTO.getDeliveryType())
                .expectedDeliveryDate(purchaseOrderInformationDTO.getExpectedDeliveryDate())
                .build();
        productSaudaResponse.setProductSaudaId(salesSaudaHelper.generateSaudaId(saudaIds));
        return productSaudaResponseRepo.save(productSaudaResponse);
    }

    /**
     * sendCreateSalesSaudaNotification - Sends a notification for creating a sale Sauda.
     * Logic: Constructs a message based on the delivery type and sends it to the sale head.
     *
     * @param purchaseOrderInformationDTO The DTO containing details of the Purchase Order Information.
     * @param data                        The Product Sauda Response DTO.
     * @param deliveryType                The type of delivery (FOR or Ex-Mill).
     */
    @Async
    protected void sendCreateSalesSaudaNotification(PurchaseOrderInformationDTO purchaseOrderInformationDTO,
                                                    ProductSaudaResponseDTO data, DeliveryType deliveryType) {
        try {
            // Get the customer name, if present, or fallback to the broker's name if not
            String partyName = "Unknown";
            if (Objects.nonNull(data.getCustomerId())) {
                partyName = customerRepo.findById(data.getCustomerId())
                        .map(Customer::getName)
                        .orElse("--");
            } else if (Objects.nonNull(data.getBrokerId())) {
                partyName = brokerRepo.findById(data.getBrokerId())
                        .map(Broker::getName)
                        .orElse("--");
            }

            // Formulate the message depending on the delivery type (FOR or Ex-Mill)
            String message;
            if (deliveryType.equals(DeliveryType.FOR)) {
                message = String.format("%s has created a new FOR sauda with %s",
                        userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                        partyName);
            } else {
                String regionName = "Unknown";
                if (purchaseOrderInformationDTO.getRegionId() != null) {
                    regionName = regionRepo.findById(purchaseOrderInformationDTO.getRegionId())
                            .map(Region::getRegionName)
                            .orElse("Unknown");
                }
                message = String.format("%s has created a new Ex-Mill sauda with %s for %s",
                        userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                        partyName,
                        regionName);
            }

            // Send the notification
            firebaseService.sendNotification(
                    "New Direct Open Sauda",
                    message,
                    "saudaSummaryList",
                    Roles.SALE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    Map.of(
                                            "title", data.getCreatedAt(),
                                            "data", data,
                                            "from", ProductResponse.COMMIT
                                    )
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending notification when perform create a sale sauda: {}", e.getMessage());
        }
    }

    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        if (dispatchDeliveryDTO.getDispatchType().equals(DispatchType.CREDIT)) {
            if (dispatchDeliveryDTO.getProductSaudaResponseId() == null) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Required.message", null));
            }
            ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Invalid.message", null)));
            OpenSalesSauda openSalesSauda = openSalesSaudaRepo.findByPurchaseOrderInformationId(
                    purchaseOrderInformationRepo.findByProductSaudaResponseId(productSaudaResponse.getId())
                            .orElseThrow(() -> new AppException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Invalid.message", null)))
                            .getId()
            ).orElseThrow(() -> new AppException(massagesUtil.languageProcess("OpenSaudaService.openSalesSauda.notFound.message", null)));

            ProductResponse status;
            AtomicReference<BigDecimal> totalQuantity = new AtomicReference<>(BigDecimal.ZERO);
            dispatchDeliveryDTO.getDeliveryLog().forEach(log -> log.getDispatchProducts().forEach(
                    record -> totalQuantity.getAndUpdate(
                            qty -> qty.add(record.getQuantity()
                            ))
            ));
            if (totalQuantity.get().compareTo(openSalesSauda.getTotalQuantity()) >= 0) {
                log.info("Full Dispatch");
                status = ProductResponse.DISPATCHED;
            } else {
                log.info("Partial Dispatch");
                status = ProductResponse.SCHEDULED;
            }

            DispatchDelivery dispatchDelivery = DispatchDelivery.builder()
                    .productSaudaResponseId(productSaudaResponse.getId())
                    .dispatchType(dispatchDeliveryDTO.getDispatchType())
                    .status(DispatchStatus.DISPATCHED)
                    .deliveryType(dispatchDeliveryDTO.getDeliveryType() == null ? DeliveryType.EX_MILL : dispatchDeliveryDTO.getDeliveryType())
                    .loadingCharges(dispatchDeliveryDTO.getLoadingCharges())
                    .senderName(dispatchDeliveryDTO.getSenderName())
                    .brokerId(dispatchDeliveryDTO.getBrokerId())
                    .customerId(dispatchDeliveryDTO.getCustomerId())
                    .build();

            List<DispatchProductsRecord> dispatchProductsRecords = new ArrayList<>();

            List<Long> productIds = dispatchDeliveryDTO.getDeliveryLog().stream()
                    .flatMap(log -> log.getDispatchProducts().stream().map(DispatchProductsRecordDTO::getProductId))
                    .toList();

            Map<Long, ProductBagMapping> productsMap = productBagMappingRepo.findAllByIdIn(productIds).stream()
                    .collect(Collectors.toMap(ProductBagMapping::getId, productBagMapping -> productBagMapping));

            dispatchDeliveryRepo.save(dispatchDelivery);

            for (DeliveryLogDTO deliveryLogDTO : dispatchDeliveryDTO.getDeliveryLog()) {
                DeliveryLog deliveryLog = DeliveryLog.builder()
                        .transporterName(deliveryLogDTO.getTransporterName())
                        .dispatchDeliveryId(dispatchDelivery.getId())
                        .truckName(deliveryLogDTO.getTruckName())
                        .inTime(deliveryLogDTO.getInTime())
                        .outTime(deliveryLogDTO.getOutTime())
                        .build();
                deliveryLog = deliveryLogRepo.save(deliveryLog);
                for (DispatchProductsRecordDTO dispatchProductsRecordDTO : deliveryLogDTO.getDispatchProducts()) {
                    if (dispatchProductsRecords.stream().anyMatch(record -> record.getProductId().equals(dispatchProductsRecordDTO.getProductId()))) {
                        continue;
                    }
                    if (dispatchProductsRecordDTO.isPartialDispatch()) {
                        log.info("Scheduled again");
                        status = ProductResponse.SCHEDULED;
                    }
                    ProductBagMapping productBagMapping = productsMap.get(dispatchProductsRecordDTO.getProductId());
                    if (productBagMapping == null) {
                        throw new AppException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
                    }
                    // Auto-calculate quantityInQuintal from bags using SalesSaudaHelper
                    BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : BigDecimal.ONE;
                    BigDecimal npu = productBagMapping.getNoPerUnit() != null ? productBagMapping.getNoPerUnit() : BigDecimal.ONE;
                    DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                            .productId(productBagMapping.getId())
                            .deliveryLogId(deliveryLog.getId())
                            .quantity(dispatchProductsRecordDTO.getQuantity())
                            .quantityInQuintal(salesSaudaHelper.getWeightInQuintal(dispatchProductsRecordDTO.getQuantity(), bw, npu))
                            .build();
                    dispatchProductsRecords.add(dispatchProductsRecord);
                }
            }
            log.info(" Status {}", productSaudaResponse.getOfficerStatus());
            productSaudaResponse.setOfficerStatus(status);
            productSaudaResponseRepo.save(productSaudaResponse);
            dispatchDeliveryService.saveDispatchProductsRecords(dispatchProductsRecords);
            applyDispatchToStock(dispatchProductsRecords, dispatchDelivery.getCreatedAt());
            log.info(" Update One Status {}", productSaudaResponse.getOfficerStatus());

            DispatchDeliveryDTO deliveryDTO = mapFromDispatchDeliveryEntity(dispatchDelivery);
            dispatchDeliveryService.sendOrderDispatchNotification(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            dispatchDeliveryService.sendOrderDispatchNotificationSalesExecutive(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            dispatchDeliveryService.linkChallanOnDispatch(dispatchDelivery.getId());
            return deliveryDTO;
        } else {
            DispatchDelivery dispatchDelivery = DispatchDelivery.builder()
                    .productSaudaResponseId(dispatchDeliveryDTO.getProductSaudaResponseId())
                    .dispatchType(dispatchDeliveryDTO.getDispatchType())
                    .status(DispatchStatus.DISPATCHED)
                    .deliveryType(dispatchDeliveryDTO.getDeliveryType() == null ? DeliveryType.EX_MILL : dispatchDeliveryDTO.getDeliveryType())
                    .loadingCharges(dispatchDeliveryDTO.getLoadingCharges())
                    .senderName(dispatchDeliveryDTO.getSenderName())
                    .brokerId(dispatchDeliveryDTO.getBrokerId())
                    .customerId(dispatchDeliveryDTO.getCustomerId())
                    .build();

            List<DispatchProductsRecord> dispatchProductsRecords = new ArrayList<>();

            List<Long> productIds = dispatchDeliveryDTO.getDeliveryLog().stream()
                    .flatMap(log -> log.getDispatchProducts().stream().map(DispatchProductsRecordDTO::getProductId))
                    .toList();
            Map<Long, ProductBagMapping> productsMap = productBagMappingRepo.findAllById(productIds).stream()
                    .collect(Collectors.toMap(ProductBagMapping::getId, productBagMapping -> productBagMapping));

            dispatchDeliveryRepo.save(dispatchDelivery);

            for (DeliveryLogDTO deliveryLogDTO : dispatchDeliveryDTO.getDeliveryLog()) {
                DeliveryLog deliveryLog = DeliveryLog.builder()
                        .transporterName(deliveryLogDTO.getTransporterName())
                        .dispatchDeliveryId(dispatchDelivery.getId())
                        .truckName(deliveryLogDTO.getTruckName())
                        .inTime(deliveryLogDTO.getInTime())
                        .outTime(deliveryLogDTO.getOutTime())
                        .build();
                deliveryLog = deliveryLogRepo.save(deliveryLog);
                for (DispatchProductsRecordDTO dispatchProductsRecordDTO : deliveryLogDTO.getDispatchProducts()) {
                    if (dispatchProductsRecords.stream().anyMatch(record -> record.getProductId().equals(dispatchProductsRecordDTO.getProductId()))) {
                        continue;
                    }
                    ProductBagMapping productBagMapping = productsMap.get(dispatchProductsRecordDTO.getProductId());
                    if (productBagMapping == null) {
                        throw new AppException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
                    }
                    // Auto-calculate quantityInQuintal from bags using SalesSaudaHelper
                    BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : BigDecimal.ONE;
                    BigDecimal npu = productBagMapping.getNoPerUnit() != null ? productBagMapping.getNoPerUnit() : BigDecimal.ONE;
                    DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                            .productId(productBagMapping.getId())
                            .deliveryLogId(deliveryLog.getId())
                            .quantity(dispatchProductsRecordDTO.getQuantity())
                            .quantityInQuintal(salesSaudaHelper.getWeightInQuintal(dispatchProductsRecordDTO.getQuantity(), bw, npu))
                            .build();
                    dispatchProductsRecords.add(dispatchProductsRecord);
                }
            }
            dispatchDeliveryService.saveDispatchProductsRecords(dispatchProductsRecords);
            applyDispatchToStock(dispatchProductsRecords, dispatchDelivery.getCreatedAt());
            dispatchDeliveryService.linkChallanOnDispatch(dispatchDelivery.getId());
            return mapFromDispatchDeliveryEntity(dispatchDelivery);
        }

    }

    private void applyDispatchToStock(List<DispatchProductsRecord> records, java.time.LocalDateTime fallbackTime) {
        for (DispatchProductsRecord record : records) {
            if (record.getProductId() == null || record.getQuantityInQuintal() == null) {
                continue;
            }
            try {
                stockManagementService.updateDispatch(
                        record.getProductId(),
                        record.getQuantityInQuintal(),
                        java.util.Objects.requireNonNullElse(fallbackTime, java.time.LocalDateTime.now())
                );
            } catch (Exception ex) {
                log.warn("Open sauda stock dispatch update skipped for productId={} due to: {}", record.getProductId(), ex.getMessage());
            }
        }
    }
}
