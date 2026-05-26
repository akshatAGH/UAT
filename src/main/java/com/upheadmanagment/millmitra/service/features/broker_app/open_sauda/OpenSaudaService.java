/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.EditOpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.OpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.UpdateSaudaProductRequest;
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
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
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
        salesSaudaHelper.applyScheduledDeliveryDates(
                purchaseOrderInformation,
                purchaseOrderInformationDTO.getScheduledDeliveryDate(),
                purchaseOrderInformationDTO.getExpectedDeliveryDate());
        if (purchaseOrderInformation.getExpectedDeliveryDate() == null
                && purchaseOrderInformationDTO.getExpectedDeliveryDate() != null) {
            purchaseOrderInformation.setExpectedDeliveryDate(
                    purchaseOrderInformationDTO.getExpectedDeliveryDate().toLocalDate().atTime(23, 59, 59));
        }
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

    /**
     * editOpenSauda – Full header-level edit of an Open Sales Sauda.
     *
     * <p>Updates all party, logistical and billing fields on the
     * {@link PurchaseOrderInformation} record in one call.  When {@link EditOpenSaudaRequest#getTotalQuantity()}
     * is provided, the corresponding {@link OpenSalesSauda} ceiling is also updated.
     *
     * <p>Only non-{@code null} fields are applied (partial-update semantics).
     * {@code brokerId} / {@code customerId} &le; 0 clears the association.
     * Date fields are normalised to end-of-day ({@code 23:59:59}) before persistence.
     *
     * @param id      The {@code PurchaseOrderInformation} entity ID.
     * @param request DTO carrying the fields to update.
     * @return Updated {@link PurchaseOrderInformationDTO}.
     * @throws EntityNotFoundException If no active record exists for the given ID.
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @Transactional
    public PurchaseOrderInformationDTO editOpenSauda(Long id, EditOpenSaudaRequest request)
            throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);
        applyOpenSaudaHeaderEdits(poi, request);
        if ((request.getProducts() != null && !request.getProducts().isEmpty())
                || (request.getRemovedProductSaudaIds() != null && !request.getRemovedProductSaudaIds().isEmpty())) {
            salesSaudaHelper.applyProductListEdits(
                    poi,
                    request.getProducts(),
                    request.getRemovedProductSaudaIds(),
                    userAuthProvider.getUserDetails().getMills());
        }

        poi = purchaseOrderInformationRepo.save(poi);
        salesSaudaHelper.syncProductSaudaResponseHeader(poi);

        // ── Open-sauda ceiling update ─────────────────────────────────────────
        if (request.getTotalQuantity() != null) {
            openSalesSaudaRepo.findByPurchaseOrderInformationId(poi.getId()).ifPresent(oss -> {
                oss.setTotalQuantity(request.getTotalQuantity());
                openSalesSaudaRepo.save(oss);
            });
        }

        log.info("Open sauda header updated for PurchaseOrderInformation id={}", id);
        return this.mapFromDirectDispatchEntity(poi);
    }

    private void applyOpenSaudaHeaderEdits(PurchaseOrderInformation poi, EditOpenSaudaRequest request) {
        if (request.getBrokerId() != null) {
            poi.setBrokerId(request.getBrokerId() > 0 ? request.getBrokerId() : null);
        }
        if (request.getCustomerId() != null) {
            poi.setCustomerId(request.getCustomerId() > 0 ? request.getCustomerId() : null);
        }
        if (request.getContactName() != null) {
            poi.setContactName(request.getContactName());
        }
        if (request.getMobileNumber() != null) {
            poi.setMobileNumber(request.getMobileNumber());
        }
        if (request.getSupplierName() != null) {
            poi.setSupplierName(request.getSupplierName());
        }
        if (request.getStateId() != null) {
            poi.setStateId(request.getStateId());
        }
        if (request.getRegionId() != null) {
            poi.setRegionId(request.getRegionId());
        }
        if (request.getAddress() != null) {
            poi.setAddress(request.getAddress());
        }
        if (request.getDeliveryType() != null) {
            poi.setDeliveryType(request.getDeliveryType());
        }
        if (org.springframework.util.StringUtils.hasText(request.getPurchaseOrderNumber())) {
            poi.setPurchaseOrderNumber(request.getPurchaseOrderNumber());
        }
        if (request.getPurchaseOrderDate() != null) {
            poi.setPurchaseOrderDate(request.getPurchaseOrderDate());
        }
        if (request.getScheduledDeliveryDate() != null) {
            salesSaudaHelper.applyScheduledDeliveryDates(
                    poi, request.getScheduledDeliveryDate(), request.getExpectedDeliveryDate());
        } else if (request.getExpectedDeliveryDate() != null) {
            salesSaudaHelper.applyScheduledDeliveryDates(poi, null, request.getExpectedDeliveryDate());
        }
        if (request.getSaudaExpiry() != null) {
            poi.setSaudaExpiry(request.getSaudaExpiry().toLocalDate().atTime(23, 59, 59));
        }
        if (request.getBillingAmount() != null) {
            poi.setBillingAmount(request.getBillingAmount());
        }
        if (request.getFreightAmount() != null) {
            poi.setFreightAmount(request.getFreightAmount());
        }
        if (request.getAdditionalAmount() != null) {
            poi.setAdditionalAmount(request.getAdditionalAmount());
        }
        if (request.getDiscount() != null) {
            poi.setDiscount(request.getDiscount());
        }
        if (request.getDiscountUnit() != null && !request.getDiscountUnit().isBlank()) {
            poi.setDiscountUnit(request.getDiscountUnit());
        }
        if (request.getGST() != null) {
            poi.setGST(request.getGST());
        }
        if (request.getTotalAmount() != null) {
            poi.setTotalAmount(request.getTotalAmount());
        }
    }

    @Transactional
    public PurchaseOrderInformationDTO updateSaudaProduct(Long purchaseOrderId, Long saudaItemId, UpdateSaudaProductRequest request)
            throws EntityNotFoundException, ExecutionNotAllowException {
        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        DirectSaudaProduct item = directSaudaProductRepo.findByIdAndPurchaseOrderInformationIdAndDeletedFalse(saudaItemId, poi)
                .orElseThrow(() -> new EntityNotFoundException("Sauda product item not found."));

        if (request.getProductId() != null) {
            item.setProductId(request.getProductId());
        }
        if (request.getOutsourceMainProductId() != null) {
            item.setOutsourceMainProductId(request.getOutsourceMainProductId());
        }

        ProductBagMapping pbm = productBagMappingRepo.findById(item.getProductId()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        if (request.getQuantityPerBag() != null) {
            item.setProductQuantityPerBag(request.getQuantityPerBag());
            item.setProductQuantityPerQuintal(salesSaudaHelper.getQuintalValueFromBag(request.getQuantityPerBag(), bw, npu));
            item.setType("BAG");
        } else if (request.getQuantityPerUnit() != null) {
            item.setProductQuantityPerQuintal(request.getQuantityPerUnit());
            item.setProductQuantityPerBag(salesSaudaHelper.getBagValueFromQuintal(request.getQuantityPerUnit(), bw, npu));
            item.setType("QUINTAL");
        }

        if (request.getUnitPricePerQuintal() != null) {
            item.setUnitPricePerQuintal(request.getUnitPricePerQuintal());
        }
        if (request.getFreightAmount() != null) {
            item.setFreightAmount(request.getFreightAmount());
        }
        if (request.getAdditionalAmount() != null) {
            item.setAdditionalAmount(request.getAdditionalAmount());
        }

        directSaudaProductRepo.save(item);
        return this.mapFromDirectDispatchEntity(poi);
    }

    @Transactional
    public PurchaseOrderInformationDTO removeSaudaProduct(Long purchaseOrderId, Long saudaItemId)
            throws EntityNotFoundException, ExecutionNotAllowException {
        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        DirectSaudaProduct item = directSaudaProductRepo.findByIdAndPurchaseOrderInformationIdAndDeletedFalse(saudaItemId, poi)
                .orElseThrow(() -> new EntityNotFoundException("Sauda product item not found."));
        item.setDeleted(true);
        directSaudaProductRepo.save(item);
        return this.mapFromDirectDispatchEntity(poi);
    }

    /**
     * addSaudaProduct – Appends a new product line to an existing Open Sales Sauda.
     *
     * <p>Pricing defaults (Ex-Mill unit price) and freight zeroing (EX_MILL delivery type)
     * follow the same rules as the original open-sauda creation.
     *
     * @param purchaseOrderId The {@code PurchaseOrderInformation} entity ID.
     * @param product         Product line details.
     * @return Updated {@link PurchaseOrderInformationDTO} with the new product line included.
     * @throws EntityNotFoundException  If no active record exists for the given ID.
     * @throws InvalidArgumentException If {@code product.id()} is {@code null}.
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @Transactional
    public PurchaseOrderInformationDTO addSaudaProduct(Long purchaseOrderId, DirectProductRequest product)
            throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {

        if (product.id() == null) {
            throw new InvalidArgumentException("Product ID is required.");
        }

        com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        ProductBagMapping pbm = productBagMappingRepo.findById(product.id()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        BigDecimal valuePerQuintal;
        BigDecimal valuePerBag;
        String type;

        if (product.quantityPerBag() != null) {
            valuePerQuintal = salesSaudaHelper.getQuintalValueFromBag(product.quantityPerBag(), bw, npu);
            valuePerBag = product.quantityPerBag();
            type = "BAG";
        } else if (product.quantityPerUnit() != null) {
            valuePerQuintal = product.quantityPerUnit();
            valuePerBag = salesSaudaHelper.getBagValueFromQuintal(product.quantityPerUnit(), bw, npu);
            type = "QUINTAL";
        } else {
            valuePerQuintal = null;
            valuePerBag = null;
            type = null;
        }

        BigDecimal unitPrice = Objects.requireNonNullElseGet(product.productUnitPrice(), () -> {
            List<com.upheadmanagment.millmitra.entity.prices.ExMillPrice> prices =
                    exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(product.id(), authUserDetails.getMills());
            return prices.stream()
                    .map(com.upheadmanagment.millmitra.entity.prices.ExMillPrice::getUnitPricePerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(prices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(prices.size()), 3, RoundingMode.DOWN);
        });

        DirectSaudaProduct newItem = DirectSaudaProduct.builder()
                .productId(product.id())
                .outsourceMainProductId(product.outsourceMainProductId())
                .productQuantityPerQuintal(valuePerQuintal)
                .productQuantityPerBag(valuePerBag)
                .unitPricePerQuintal(unitPrice)
                .type(type)
                .purchaseOrderInformationId(poi)
                .build();

        if (DeliveryType.EX_MILL.equals(poi.getDeliveryType())) {
            newItem.setFreightAmount(BigDecimal.ZERO);
            newItem.setAdditionalAmount(BigDecimal.ZERO);
        } else {
            newItem.setFreightAmount(product.freightAmount());
            newItem.setAdditionalAmount(product.additionalAmount());
        }

        directSaudaProductRepo.save(newItem);
        log.info("New product line {} added to open sauda PurchaseOrderInformation id={}", product.id(), purchaseOrderId);
        return this.mapFromDirectDispatchEntity(poi);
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
