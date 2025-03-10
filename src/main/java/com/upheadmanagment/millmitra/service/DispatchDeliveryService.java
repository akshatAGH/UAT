/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DispatchDeliveryService {

    @Autowired
    private ModelMapper modelMapper;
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
    private ProductService productService;
    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        if (dispatchDeliveryDTO.getProductSaudaResponseId() == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Required.message",null));
        }
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.Invalid.message",null)));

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
                    throw new AppException("Invalid Request");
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

        dispatchProductsRecordRepo.saveAll(dispatchProductsRecords);

        return mapFromEntity(dispatchDelivery);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesFilteredMIll() {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();

        return dispatchDeliveryRepo.findAllByCreatedByIn(userIds)
                .stream()
                .map(this::mapFromEntity)
                .toList();

    }

    public DispatchDeliveryDTO getDispatchDeliveryById(Long id) {
        return dispatchDeliveryRepo.findById(id)
                .map(this::mapFromEntity)
                .orElse(null);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime today) {
        LocalDateTime from = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime to = Objects.requireNonNullElse(today, LocalDateTime.now()).withHour(23).withMinute(59).withSecond(59);
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(from, to, userIds)
                .stream()
                .map(this::mapFromEntity)
                .toList();
    }


    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime fromDate, LocalDateTime toDate) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate.toLocalDate().atTime(23, 59, 59));
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(fromDate, toDate, userIds)
                .stream()
                .map(this::mapFromEntity)
                .toList();
    }

    public DispatchDeliveryDTO mapFromEntity(DispatchDelivery dispatchDelivery) {
        List<DeliveryLog> deliveryLog = deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDelivery.getId());
        List<DispatchProductsRecord> dispatchProductsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(
                deliveryLog.stream().map(DeliveryLog::getId).toList()
        );

        DispatchDeliveryDTO dto = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);
        dto.setDeliveryLog(
                deliveryLog.stream()
                        .map(log -> {
                            DeliveryLogDTO logDTO = modelMapper.map(log, DeliveryLogDTO.class);
                            logDTO.setDispatchProducts(
                                    dispatchProductsRecords.stream()
                                            .filter(record -> record.getDeliveryLogId().equals(log.getId()))
                                            .map(
                                                    record -> {
                                                        Optional<ProductBagMapping> productBagMapping = productBagMappingRepo.findById(record.getProductId());
                                                        return DispatchProductsRecordDTO.builder()
                                                                .productId(record.getProductId())
                                                                .productName(productBagMapping.isPresent() ?
                                                                        productService.mapFromProductBagMapping(productBagMapping.get()).getProductSKU()
                                                                        : "--")
                                                                .quantity(record.getQuantity())
                                                                .build();
                                                    }
                                            )
                                            .toList()
                            );
                            return logDTO;
                        })
                        .toList()
        );
        return dto;
    }

}
