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
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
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

    /**
     * Creates a new DispatchDelivery based on the provided DispatchDeliveryDTO.
     * <p>
     * - Validates the input DTO.
     * - Handles logic for CREDIT and other delivery types.
     * - Saves DispatchDelivery and associated records.
     * - Sends notifications for the created DispatchDelivery.
     *
     * @param dispatchDeliveryDTO The DTO containing DispatchDelivery details.
     * @return The created DispatchDeliveryDTO.
     * @throws AppException             If there is an application-specific error.
     * @throws InvalidArgumentException If the input DTO is invalid.
     */
    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        if (dispatchDeliveryDTO.getDispatchType().equals(DispatchType.CREDIT)) {
            if (dispatchDeliveryDTO.getProductSaudaResponseId() == null) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Required.message", null));
            }
            ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Invalid.message", null)));

            ValidRequest validRequest = isValidDispatchRequest(dispatchDeliveryDTO, productSaudaResponse);
            if (!validRequest.allMatch) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.badRequest.message"));
            }

            ProductResponse status;
            if (validRequest.partialDispatch) {
                log.info("Partial Dispatch");
                status = ProductResponse.SCHEDULED;
            } else {
                log.info("Full Dispatch");
                status = ProductResponse.DISPATCHED;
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
                        log.info("Scheduled again");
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
            log.info(" Status {}", productSaudaResponse.getOfficerStatus());
            productSaudaResponse.setOfficerStatus(status);
            productSaudaResponseRepo.save(productSaudaResponse);
            saveDispatchProductsRecords(dispatchProductsRecords);
            log.info(" Update One Status {}", productSaudaResponse.getOfficerStatus());

            DispatchDeliveryDTO deliveryDTO = mapFromDispatchDeliveryEntity(dispatchDelivery);
            sendOrderDispatchNotification(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            sendOrderDispatchNotificationSalesExecutive(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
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
                    DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                            .productId(productBagMapping.getId())
                            .deliveryLogId(deliveryLog.getId())
                            .quantity(dispatchProductsRecordDTO.getQuantity())
                            .build();
                    dispatchProductsRecords.add(dispatchProductsRecord);
                }
            }
            saveDispatchProductsRecords(dispatchProductsRecords);
            return mapFromDispatchDeliveryEntity(dispatchDelivery);
        }

    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param records The DispatchDelivery entity to map.
     */
    @Transactional
    public void saveDispatchProductsRecords(List<DispatchProductsRecord> records) {
        dispatchProductsRecordRepo.saveAll(records);
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @return The mapped DispatchDeliveryDTO.
     */
    @SneakyThrows
    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesFilteredMIll() {
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));

        return dispatchDeliveryRepo.findAllByMillIds(millsJson)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();

    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param id The DispatchDelivery entity to map.
     * @return The mapped DispatchDeliveryDTO.
     */
    public DispatchDeliveryDTO getDispatchDeliveryById(Long id) {
        return dispatchDeliveryRepo.findById(id)
                .map(this::mapFromDispatchDeliveryEntity)
                .orElse(null);
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param millIds The DispatchDelivery entity to map.
     * @return The mapped DispatchDeliveryDTO.
     */
    @SneakyThrows
    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime today, List<Long> millIds) {
        LocalDateTime from = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime to = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(23).withMinute(59).withSecond(59);
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        List<Long> millId;
        if (isAdmin) {
            millId = millRepo.findAllByDeletedFalse().stream().map(Mill::getId).toList();
        } else if (Objects.nonNull(millIds)) {
            millId = millIds;
        } else {
            millId = userAuthProvider.getUserDetails().getMills();
        }
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millId, List.of()));
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndMillIdsInAndDeletedFalse(from, to, millsJson)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param dispatchDeliveryDTO The DispatchDelivery entity to map.
     * @return The mapped DispatchDeliveryDTO.
     */
    public DispatchDeliveryDTO updateDispatchReport(DispatchDeliveryDTO dispatchDeliveryDTO) throws EntityNotFoundException {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(dispatchDeliveryDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBillWeight(), dispatchDelivery::setBillWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getKathaWeight(), dispatchDelivery::setKathaWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getLoadingCharges(), dispatchDelivery::setLoadingCharges);
        return mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
    }

    @Transactional
    public List<DispatchDeliveryDTO> batchUpdateDispatchReport(List<DispatchDeliveryDTO> dispatchDeliveryDTOS) throws EntityNotFoundException {

        List<DispatchDeliveryDTO> res = new ArrayList<>();

        for (DispatchDeliveryDTO dispatchDeliveryDTO : dispatchDeliveryDTOS) {
            try {
                DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findByIdAndDeletedFalse(dispatchDeliveryDTO.getId())
                        .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));

                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBillWeight(), dispatchDelivery::setBillWeight);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getKathaWeight(), dispatchDelivery::setKathaWeight);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getLoadingCharges(), dispatchDelivery::setLoadingCharges);

                DispatchDeliveryDTO mappedDto = mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
                res.add(mappedDto);
            } catch (Exception e) {
                System.err.println("Skipping ID: " + dispatchDeliveryDTO.getId() + " due to error: " + e.getMessage());
                continue;
            }
        }
        return res;
    }


    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param fromDate The DispatchDelivery entity to map.
     * @param toDate   The DispatchDelivery entity to map.
     * @param cron     The DispatchDelivery entity to map.
     * @param millIds  The DispatchDelivery entity to map.
     * @return The mapped DispatchDeliveryDTO.
     */
    @SneakyThrows
    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> millIds) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate.toLocalDate().atTime(23, 59, 59));
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        List<Long> millId;
        if (isAdmin) {
            millId = millRepo.findAllByDeletedFalse().stream().map(Mill::getId).toList();
        } else if (cron) {
            millId = millIds;
        } else {
            millId = userAuthProvider.getUserDetails().getMills();
        }
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millId, List.of()));

        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndMillIdsInAndDeletedFalse(fromDate, toDate, millsJson)
                .stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param dispatchType The DispatchDelivery entity to map.
     */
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
            log.error("Error in sending order dispatch notification to sales head: {}", e.getMessage());
        }
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param dispatchType The DispatchDelivery entity to map.
     */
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
            log.error("Error in sending order dispatch notification sales executive: {}", e.getMessage());
        }
    }

    private ValidRequest isValidDispatchRequest(DispatchDeliveryDTO dispatchDeliveryDTO, ProductSaudaResponse productSaudaResponse) {
        // 1. Extract expected products and quantities from ProductSaudaResponse
        Map<Long, BigDecimal> expectedQuantities = new HashMap<>();
        // (Assumption: This is a simplified example, adapt based on your domain structure)
        // If multiple products per sauda, retrieve accordingly.
        if (productSaudaResponse.getProductId() != null) {
            // For single product
            expectedQuantities.put(productSaudaResponse.getProductId(), productSaudaResponse.getQuantityPerBag());
        }
        // If ProductSaudaResponse contains a list, loop and add here

        // 2. Extract dispatched products and quantities from request (DTO)
        Map<Long, BigDecimal> dispatchedQuantities = new HashMap<>();
        if (dispatchDeliveryDTO.getDeliveryLog() != null) {
            for (DeliveryLogDTO log : dispatchDeliveryDTO.getDeliveryLog()) {
                if (log.getDispatchProducts() != null) {
                    for (DispatchProductsRecordDTO dp : log.getDispatchProducts()) {
                        Long productId = dp.getProductId();
                        BigDecimal qty = dp.getQuantity();
                        dispatchedQuantities.merge(productId, qty, BigDecimal::add);
                    }
                }
            }
        }

        // 3. Check all expected products are present and the quantity matches
        boolean allMatch = true;
        boolean partialDispatch = false;
        for (Map.Entry<Long, BigDecimal> expected : expectedQuantities.entrySet()) {
            Long productId = expected.getKey();
            BigDecimal expectedQty = expected.getValue();

            BigDecimal dispatchedQty = dispatchedQuantities.getOrDefault(productId, BigDecimal.ZERO);

            if (dispatchedQty.compareTo(expectedQty) < 0) {
                partialDispatch = true; // less than expected, so is partial
                allMatch = false;       // Does not match full expected
            } else if (dispatchedQty.compareTo(expectedQty) > 0) {
                // Over-dispatch, invalid case
                return new ValidRequest(false, partialDispatch);
            }
        }

        // If any product is missing from dispatched list but present in expected, also partial/invalid.
        if (!dispatchedQuantities.keySet().containsAll(expectedQuantities.keySet())) {
            partialDispatch = true;
            allMatch = false;
        }

        // Optionally, you may also want to return a result object with both booleans
        // For now: valid means allMatch, else false
        return new ValidRequest(allMatch, partialDispatch);
    }

    private record ValidRequest(boolean allMatch, boolean partialDispatch) {
    }
}
