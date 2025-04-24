/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DispatchDeliveryService extends BaseService {

    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private DeliveryLogRepo deliveryLogRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private DispatchProductsRecordRepo dispatchProductsRecordRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ProductService productService;
    @Autowired
    private ObjectMapper objectMapper;

    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        if (dispatchDeliveryDTO.getDeliveryType().name().equalsIgnoreCase(DispatchType.CREDIT.name())) {
            if (dispatchDeliveryDTO.getProductSaudaResponseId() == null) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Required.message", null));
            }
            ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Invalid.message", null)));

            ProductResponse status = ProductResponse.DISPATCHED;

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
            Map<Long, ProductBagMapping> productsMap = productBagMappingRepo.findAllById(productIds).stream()
                    .collect(Collectors.toMap(ProductBagMapping::getId, productBagMapping -> productBagMapping));

            productSaudaResponse.setOfficerStatus(status);
            productSaudaResponseRepo.save(productSaudaResponse);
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
                        status = ProductResponse.SCHEDULED;
                    }
                    ProductBagMapping productBagMapping = productsMap.get(dispatchProductsRecordDTO.getProductId());
                    if (productBagMapping == null) {
                        throw new AppException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
                    }
                    DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                            .productId(productBagMapping.getId())
                            .deliveryLogId(deliveryLog.getId())
                            .quantity(dispatchProductsRecordDTO.getQuantity())
                            .build();
                    dispatchProductsRecords.add(dispatchProductsRecord);
                }
            }
            productSaudaResponse.setOfficerStatus(status);
            productSaudaResponseRepo.save(productSaudaResponse);

            saveDispatchProductsRecords(dispatchProductsRecords);

            DispatchDeliveryDTO deliveryDTO = mapFromDispatchDeliveryEntity(dispatchDelivery);
            sendOrderDispatchNotification(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            sendOrderDispatchNotificationSalesExecutive(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            return deliveryDTO;
        } else {
            ProductResponse status = ProductResponse.DISPATCHED;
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
                    if (dispatchProductsRecordDTO.isPartialDispatch()) {
                        status = ProductResponse.SCHEDULED;
                    }
                    ProductBagMapping productBagMapping = productsMap.get(dispatchProductsRecordDTO.getProductId());
                    if (productBagMapping == null) {
                        throw new AppException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
                    }
                    DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                            .productId(productBagMapping.getId())
                            .deliveryLogId(deliveryLog.getId())
                            .quantity(dispatchProductsRecordDTO.getQuantity())
                            .build();
                    dispatchProductsRecords.add(dispatchProductsRecord);
                }
            }
            saveDispatchProductsRecords(dispatchProductsRecords);
            DispatchDeliveryDTO deliveryDTO = mapFromDispatchDeliveryEntity(dispatchDelivery);
            return deliveryDTO;
        }

    }

    @Transactional
    public void saveDispatchProductsRecords(List<DispatchProductsRecord> records) {
        dispatchProductsRecordRepo.saveAll(records);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesFilteredMIll() {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();

        return dispatchDeliveryRepo.findAllByCreatedByIn(userIds)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();

    }

    public DispatchDeliveryDTO getDispatchDeliveryById(Long id) {
        return dispatchDeliveryRepo.findById(id)
                .map(this::mapFromDispatchDeliveryEntity)
                .orElse(null);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime today, List<Long> millIds) {
        LocalDateTime from = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime to = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(23).withMinute(59).withSecond(59);
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        List<Long> userIds;
        if (isAdmin) {
            userIds = userMillRepo.findAllByDeletedFalse().stream().map(UserMill::getUserId).toList();
        } else if (Objects.nonNull(millIds)) {
            userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(millIds).stream().map(UserMill::getUserId).toList();
        } else {
            userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        }
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(from, to, userIds)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    public DispatchDeliveryDTO updateDispatchReport(DispatchDeliveryDTO dispatchDeliveryDTO) throws EntityNotFoundException {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(dispatchDeliveryDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBillWeight(), dispatchDelivery::setBillWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getKathaWeight(), dispatchDelivery::setKathaWeight);
        return mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> userIDS) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate.toLocalDate().atTime(23, 59, 59));
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        List<Long> userIds;
        if (isAdmin) {
            userIds = userMillRepo.findAllByDeletedFalse().stream().map(UserMill::getUserId).toList();
        } else if (cron) {
            userIds = userIDS;
        } else {
            userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        }
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(fromDate, toDate, userIds)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    @Async
    protected void sendOrderDispatchNotification(ProductSaudaResponse data, DeliveryType deliveryType, DispatchType dispatchType, DispatchDeliveryDTO dto) {
        try {
            String productBagMappingNames = dto.getDeliveryLog().stream()
                    .map(e -> e.getDispatchProducts().stream().map(i ->
                            i.getQuantity() + " of " + i.getProductName()
                    ).collect(Collectors.collectingAndThen(
                            Collectors.toList(), list -> String.join(", ", list)
                    ))).collect(Collectors.joining(", "));
            String senderName = userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName();
            String message = "";
            if (dispatchType == DispatchType.CASH) {
                message = "Cash sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
            } else {
                if (deliveryType == DeliveryType.EX_MILL) {
                    message = "Ex-Mill sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
                } else if (deliveryType == DeliveryType.FOR) {
                    message = "FOR sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
                }
            }

            firebaseService.sendNotification("Order dispatched", message, "saudaSummaryList", Roles.SALE_HEAD, Map.of(
                    "arguments", objectMapper.writeValueAsString(
                            Map.of(
                                    "title", data.getCreatedAt(),
                                    "data", data,
                                    "from", "commitList"
                            )
                    )
            ));
        } catch (Exception e) {
            log.error("Error in sending order dispatch notification: {}", e.getMessage());
        }
    }

    @Async
    protected void sendOrderDispatchNotificationSalesExecutive(ProductSaudaResponse data, DeliveryType deliveryType, DispatchType dispatchType, DispatchDeliveryDTO dto) {
        try {
            String productBagMappingNames = dto.getDeliveryLog().stream()
                    .map(e -> e.getDispatchProducts().stream().map(i ->
                            i.getQuantity() + " of " + i.getProductName()
                    ).collect(Collectors.collectingAndThen(
                            Collectors.toList(), list -> String.join(", ", list)
                    ))).collect(Collectors.joining(", "));
            String senderName = userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName();
            String message = "";
            if (dispatchType == DispatchType.CASH) {
                message = "Cash sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
            } else {
                if (deliveryType == DeliveryType.EX_MILL) {
                    message = "Ex-Mill sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
                } else if (deliveryType == DeliveryType.FOR) {
                    message = "FOR sauda has been dispatched for " + senderName + " for " + productBagMappingNames;
                }
            }

            firebaseService.sendNotification("Truck dispatched", message, "dashboard", Roles.SALE_MANAGER, Map.of(
                    "arguments", objectMapper.writeValueAsString(
                            Map.of(
                                    "index", "1"
                            )
                    )
            ));
        } catch (Exception e) {
            log.error("Error in sending order dispatch notification: {}", e.getMessage());
        }
    }

}
