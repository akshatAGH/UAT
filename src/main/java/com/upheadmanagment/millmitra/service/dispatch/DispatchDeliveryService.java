/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dispatch;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.DispatchType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DeliveryLogRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchProductsRecordRepo;
import com.upheadmanagment.millmitra.repository.helper.ProductQuantity;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.entity.sauda.sales.OpenSalesSauda;
import com.upheadmanagment.millmitra.repository.sauda.sales.OpenSalesSaudaRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.challan.ChallanDeliveredQuantityAllocator;
import com.upheadmanagment.millmitra.service.challan.ChallanDeliveredQuantityAllocator.ChallanLine;
import com.upheadmanagment.millmitra.service.inventory.StockManagementService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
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
    private OpenSalesSaudaRepo openSalesSaudaRepo;
    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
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
    private ObjectMapper objectMapper;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    private DeliveryChallanRepo deliveryChallanRepo;
    @Autowired
    private ChallanItemRepo challanItemRepo;
    @Autowired
    private SalesSaudaHelper salesSaudaHelper;
    @Autowired
    private StockManagementService stockManagementService;
    @Autowired
    private DispatchWeightService dispatchWeightService;

    /**
     * Creates a new DispatchDelivery based on the provided DispatchDeliveryDTO.
     * <p>
     * - Validates the input DTO.
     * - Handles logic for CREDIT and other delivery types.
     * - Saves DispatchDelivery and associated record.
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

            initDispatchWeight(dispatchDelivery);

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
            saveDispatchProductsRecords(dispatchProductsRecords);
            applyDispatchToStock(dispatchProductsRecords, dispatchDelivery.getCreatedAt());
            log.info(" Update One Status {}", productSaudaResponse.getOfficerStatus());

            DispatchDeliveryDTO deliveryDTO = mapFromDispatchDeliveryEntity(dispatchDelivery);
            sendOrderDispatchNotification(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            sendOrderDispatchNotificationSalesExecutive(productSaudaResponse, dispatchDelivery.getDeliveryType(), dispatchDelivery.getDispatchType(), deliveryDTO);
            linkChallanOnDispatch(dispatchDelivery.getId());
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

            initDispatchWeight(dispatchDelivery);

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
            saveDispatchProductsRecords(dispatchProductsRecords);
            applyDispatchToStock(dispatchProductsRecords, dispatchDelivery.getCreatedAt());
            linkChallanOnDispatch(dispatchDelivery.getId());
            return mapFromDispatchDeliveryEntity(dispatchDelivery);
        }

    }

    /**
     * When {@code feature.delivery_challan.accessibility} is enabled, finds any
     * {@link DeliveryChallan} created for the same sauda on today's date and
     * transitions its status to {@link DispatchStatus#DISPATCHED}.
     * Also writes the cumulative dispatched quantity (in bags) back to each
     * {@link ChallanItem#setActualDeliveredQuantity(BigDecimal)} so the
     * "DELIVERED QTY" column is populated in the UI.
     * <p>
     * Exposed as {@code public} so that other dispatch paths (e.g. OpenSaudaService)
     * can trigger the same challan-link logic without duplicating it.
     *
     * @param dispatchId the dispatch-delivery id
     */
    public void linkChallanOnDispatch(Long dispatchId) {
        if (!featureSource.isEnabled("feature.delivery_challan.accessibility")) {
            return;
        }
        try {
            DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findByIdAndDeletedFalse(dispatchId).orElse(null);
            if (dispatchDelivery == null) {
                log.debug("linkChallanOnDispatch: no DispatchDelivery found for dispatchId={}", dispatchId);
                return;
            }
            linkChallanOnDispatchForDispatch(dispatchDelivery, null);
            dispatchDeliveryRepo.save(dispatchDelivery);
        } catch (Exception e) {
            log.error("linkChallanOnDispatch: failed for dispatchId={} – {}", dispatchId, e.getMessage());
        }
    }

    /**
     * Backward-compatible wrapper: when only productSaudaResponseId is known,
     * we link challan against the latest dispatch for that sauda response.
     */
    public void linkChallanOnDispatchBySaudaResponseId(Long productSaudaResponseId) {
        if (!featureSource.isEnabled("feature.delivery_challan.accessibility")) {
            return;
        }
        try {
            DispatchDelivery latestDispatch = dispatchDeliveryRepo
                    .findTopByProductSaudaResponseIdAndDeletedFalseOrderByCreatedAtDescIdDesc(productSaudaResponseId)
                    .orElse(null);
            if (latestDispatch == null) {
                log.debug("linkChallanOnDispatchBySaudaResponseId: no DispatchDelivery found for productSaudaResponseId={}", productSaudaResponseId);
                return;
            }
            linkChallanOnDispatch(latestDispatch.getId());
        } catch (Exception e) {
            log.error("linkChallanOnDispatchBySaudaResponseId: failed for productSaudaResponseId={} – {}", productSaudaResponseId, e.getMessage());
        }
    }

    /**
     * Manual link: same challan-link logic, but challanId + dispatchId are provided by user.
     * Stores challanId on dispatch and updates challan status + delivered qty.
     */
    @Transactional
    public DispatchDeliveryDTO linkChallanOnDispatchManually(Long dispatchId, Long challanId) throws EntityNotFoundException, InvalidArgumentException {
        if (dispatchId == null || challanId == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.badRequest.message", null));
        }

        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findByIdAndDeletedFalse(dispatchId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));

        DeliveryChallan challan = deliveryChallanRepo.findById(challanId).orElse(null);
        if (challan == null || challan.isDeleted()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("DispatchService.badRequest.message", null));
        }

        // minimal safety: dispatch sauda should match challan sauda (via POI)
        if (dispatchDelivery.getProductSaudaResponseId() != null) {
            PurchaseOrderInformation poi = purchaseOrderInformationRepo
                    .findByProductSaudaResponseId(dispatchDelivery.getProductSaudaResponseId())
                    .orElse(null);
            if (poi != null && challan.getSaudaId() != null && !challan.getSaudaId().equals(poi.getId())) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.badRequest.message", null));
            }
        }

        linkChallanOnDispatchForDispatch(dispatchDelivery, challan);
        return mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
    }

    private void linkChallanOnDispatchForDispatch(DispatchDelivery dispatchDelivery, DeliveryChallan explicitChallan) {
        Long productSaudaResponseId = dispatchDelivery.getProductSaudaResponseId();
        if (productSaudaResponseId == null) {
            log.debug("linkChallanOnDispatchForDispatch: dispatchId={} has no productSaudaResponseId", dispatchDelivery.getId());
            return;
        }

        PurchaseOrderInformation poi = purchaseOrderInformationRepo
                .findByProductSaudaResponseId(productSaudaResponseId)
                .orElse(null);
        if (poi == null) {
            log.debug("linkChallanOnDispatchForDispatch: no PurchaseOrderInformation found for productSaudaResponseId={}", productSaudaResponseId);
            return;
        }

        DeliveryChallan challanToLink = explicitChallan;
        if (challanToLink == null) {
            LocalDateTime base = Objects.requireNonNullElse(dispatchDelivery.getCreatedAt(), LocalDateTime.now());
            LocalDateTime dayStart = base.toLocalDate().atStartOfDay();
            LocalDateTime dayEnd = base.toLocalDate().atTime(23, 59, 59);

            List<DeliveryChallan> challans = deliveryChallanRepo
                    .findAllBySaudaIdAndChallanDateBetweenAndDeletedFalse(poi.getId(), dayStart, dayEnd);
            if (challans.isEmpty()) {
                log.debug("linkChallanOnDispatchForDispatch: no challan found for saudaId={} on {}", poi.getId(), dayStart.toLocalDate());
                return;
            }
            challanToLink = challans.stream()
                    .max(Comparator
                            .comparing(DeliveryChallan::getChallanDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(DeliveryChallan::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(DeliveryChallan::getId, Comparator.nullsLast(Comparator.naturalOrder()))
                    )
                    .orElse(challans.get(0));
        }

        // Build productId → cumulative dispatched bags map for this challan
        // (sum across all dispatches already linked to challan + current dispatch)
        List<Long> dispatchIds = dispatchDeliveryRepo.findAllByChallanIdAndDeletedFalse(challanToLink.getId())
                .stream()
                .map(DispatchDelivery::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (dispatchDelivery.getId() != null && !dispatchIds.contains(dispatchDelivery.getId())) {
            dispatchIds.add(dispatchDelivery.getId());
        }

        Map<Long, BigDecimal> productQtyMap = Collections.emptyMap();
        if (!dispatchIds.isEmpty()) {
            List<DeliveryLog> logs = deliveryLogRepo.findAllByDispatchDeliveryIdIn(dispatchIds);
            if (!logs.isEmpty()) {
                List<Long> logIds = logs.stream().map(DeliveryLog::getId).filter(Objects::nonNull).toList();
                if (!logIds.isEmpty()) {
                    productQtyMap = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(logIds)
                            .stream()
                            .collect(Collectors.groupingBy(
                                    DispatchProductsRecord::getProductId,
                                    Collectors.reducing(BigDecimal.ZERO,
                                            r -> Objects.requireNonNullElse(r.getQuantity(), BigDecimal.ZERO),
                                            BigDecimal::add)
                            ));
                }
            }
        }

        // Update challan status + item delivered quantities (single challan)
        log.info("linkChallanOnDispatchForDispatch: linking dispatchId={} with challanId={}",
                dispatchDelivery.getId(), challanToLink.getId());

        List<ChallanItem> items = challanItemRepo.findByDeliveryChallanIdAndDeletedFalse(challanToLink.getId());
        Map<Long, BigDecimal> deliveredByChallanItemId = buildPerItemDeliveredQuantities(items, productQtyMap);
        DeliveryChallan finalChallanToLink = challanToLink;
        for (ChallanItem item : items) {
            if (item.getId() == null) {
                continue;
            }
            BigDecimal delivered = deliveredByChallanItemId.getOrDefault(item.getId(), BigDecimal.ZERO);
            item.setActualDeliveredQuantity(delivered);
            log.debug("linkChallanOnDispatchForDispatch: challan={} challanItemId={} saudaItemId={} deliveredQty={}",
                    finalChallanToLink.getId(), item.getId(), item.getSaudaItemId(), delivered);
        }

        challanItemRepo.saveAll(items);

        // Mark challan as DISPATCHED only when every item is fully delivered.
        boolean allDelivered = !items.isEmpty() && items.stream().allMatch(item -> {
            BigDecimal required = item.getQuantityToDispatchInBags();
            if (required == null) {
                // Backward compatibility: older challans may not have quantityToDispatchInBags populated.
                // In that case, derive bags from quintal using product bag mapping (if available).
                BigDecimal inQuintal = item.getQuantityToDispatch();
                if (inQuintal != null) {
                    try {
                        required = directSaudaProductRepo.findById(item.getSaudaItemId())
                                .flatMap(dsp -> productBagMappingRepo.findByIdAndDeletedFalse(dsp.getProductId())
                                        .or(() -> productBagMappingRepo.findById(dsp.getProductId())))
                                .map(mapping -> {
                                    Double bagWeight = mapping.getBagWeight();
                                    boolean hasBagWeight = bagWeight != null && bagWeight > 0;
                                    if (!hasBagWeight) {
                                        return inQuintal;
                                    }
                                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                                    return salesSaudaHelper.getBagValueFromQuintal(inQuintal, bw, npu);
                                })
                                .orElse(inQuintal);
                    } catch (Exception ignored) {
                        required = inQuintal;
                    }
                }
            }
            BigDecimal delivered = Objects.requireNonNullElse(item.getActualDeliveredQuantity(), BigDecimal.ZERO);
            if (required == null) {
                return false;
            }
            // delivered >= required
            return delivered.compareTo(required) >= 0;
        });

        challanToLink.setStatus(allDelivered ? DispatchStatus.DISPATCHED : DispatchStatus.PENDING);
        deliveryChallanRepo.save(challanToLink);

        productSaudaResponseRepo.findById(productSaudaResponseId).ifPresent(psr -> {
            boolean markAsDispatched = allDelivered;
            Optional<OpenSalesSauda> openSalesSaudaOpt = openSalesSaudaRepo.findByPurchaseOrderInformationIdAndDeletedFalse(poi.getId());
            if (openSalesSaudaOpt.isPresent()) {
                BigDecimal totalQuantity = openSalesSaudaOpt.get().getTotalQuantity();
                if (totalQuantity != null) {
                    BigDecimal totalDispatched = deliveryChallanRepo.sumTotalQuantityBySaudaId(poi.getId());
                    markAsDispatched = allDelivered && (totalDispatched.compareTo(totalQuantity) >= 0);
                }
            }
            psr.setOfficerStatus(markAsDispatched ? ProductResponse.DISPATCHED : ProductResponse.SCHEDULED);
            productSaudaResponseRepo.save(psr);
        });

        dispatchDelivery.setChallanId(challanToLink.getId());
    }

    private Map<Long, BigDecimal> buildPerItemDeliveredQuantities(List<ChallanItem> items, Map<Long, BigDecimal> deliveredByProductId) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }
        List<ChallanLine> lines = new ArrayList<>();
        for (ChallanItem item : items) {
            if (item.getId() == null || item.getSaudaItemId() == null) {
                continue;
            }
            directSaudaProductRepo.findById(item.getSaudaItemId()).ifPresent(dsp -> {
                BigDecimal planned = ChallanDeliveredQuantityAllocator.resolvePlannedBags(
                        item, this::derivePlannedBagsFromQuintalForChallanItem);
                lines.add(new ChallanLine(item.getId(), dsp.getProductId(), planned));
            });
        }
        return ChallanDeliveredQuantityAllocator.allocate(lines, deliveredByProductId);
    }

    private BigDecimal derivePlannedBagsFromQuintalForChallanItem(ChallanItem item) {
        BigDecimal inQuintal = item.getQuantityToDispatch();
        if (inQuintal == null || item.getSaudaItemId() == null) {
            return BigDecimal.ZERO;
        }
        try {
            return directSaudaProductRepo.findById(item.getSaudaItemId())
                    .flatMap(dsp -> productBagMappingRepo.findByIdAndDeletedFalse(dsp.getProductId())
                            .or(() -> productBagMappingRepo.findById(dsp.getProductId())))
                    .map(mapping -> {
                        Double bagWeight = mapping.getBagWeight();
                        if (bagWeight == null || bagWeight <= 0) {
                            return inQuintal;
                        }
                        BigDecimal bw = BigDecimal.valueOf(bagWeight);
                        BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                        return salesSaudaHelper.getBagValueFromQuintal(inQuintal, bw, npu);
                    })
                    .orElse(inQuintal);
        } catch (Exception ignored) {
            return inQuintal;
        }
    }

    private void applyDispatchToStock(List<DispatchProductsRecord> records, LocalDateTime fallbackTime) {
        LocalDateTime stockDateTime = Objects.requireNonNullElse(fallbackTime, LocalDateTime.now());
        for (DispatchProductsRecord record : records) {
            try {
                stockManagementService.updateDispatchFromRecord(record, stockDateTime);
            } catch (Exception ex) {
                log.warn("Stock dispatch update skipped for productId={} due to: {}", record.getProductId(), ex.getMessage());
            }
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
    @Transactional
    public DispatchDeliveryDTO updateDispatchReport(DispatchDeliveryDTO dispatchDeliveryDTO) throws EntityNotFoundException {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(dispatchDeliveryDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBillWeight(), dispatchDelivery::setBillWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getKathaWeight(), dispatchDelivery::setKathaWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getLoadingCharges(), dispatchDelivery::setLoadingCharges);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBiltyNo(), dispatchDelivery::setBiltyNo);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getTallyVoucherNumber(), dispatchDelivery::setTallyVoucherNumber);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getPodImageUrls(), dispatchDelivery::setPodImageUrls);
        if (Objects.nonNull(dispatchDeliveryDTO.getInvoice())) {
            dispatchDelivery.setInvoice(dispatchDeliveryDTO.getInvoice());
        }
        return mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
    }

    @Transactional
    public DeliveryLogDTO dispatchUpdate(DeliveryLogDTO deliveryLogDTO) throws EntityNotFoundException {
        DeliveryLog deliveryLog = deliveryLogRepo.findById(deliveryLogDTO.getId()).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DeliveryLog.Invalid.message"))
        );
        PartialUpdateUtil.updateIfNotNull(deliveryLogDTO.getTransporterName(), deliveryLog::setTransporterName);
        PartialUpdateUtil.updateIfNotNull(deliveryLogDTO.getTruckName(), deliveryLog::setTruckName);
        PartialUpdateUtil.updateIfNotNull(deliveryLogDTO.getInTime(), deliveryLog::setInTime);
        PartialUpdateUtil.updateIfNotNull(deliveryLogDTO.getOutTime(), deliveryLog::setOutTime);
        deliveryLog = deliveryLogRepo.save(deliveryLog);
        return modelMapper.map(deliveryLog, DeliveryLogDTO.class);
    }

    @Transactional
    public List<DispatchDeliveryDTO> batchUpdateDispatchReport(List<DispatchDeliveryDTO> dispatchDeliveryDTOS) {

        List<DispatchDeliveryDTO> res = new ArrayList<>();

        for (DispatchDeliveryDTO dispatchDeliveryDTO : dispatchDeliveryDTOS) {
            try {
                DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findByIdAndDeletedFalse(dispatchDeliveryDTO.getId())
                        .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("DispatchDeliveryService.DispatchDelivery.Invalid.message")));

                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBillWeight(), dispatchDelivery::setBillWeight);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getKathaWeight(), dispatchDelivery::setKathaWeight);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getLoadingCharges(), dispatchDelivery::setLoadingCharges);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getBiltyNo(), dispatchDelivery::setBiltyNo);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getTallyVoucherNumber(), dispatchDelivery::setTallyVoucherNumber);
                PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getPodImageUrls(), dispatchDelivery::setPodImageUrls);
                if (Objects.nonNull(dispatchDeliveryDTO.getInvoice())) {
                    dispatchDelivery.setInvoice(dispatchDeliveryDTO.getInvoice());
                }

                DispatchDeliveryDTO mappedDto = mapFromDispatchDeliveryEntity(dispatchDeliveryRepo.save(dispatchDelivery));
                res.add(mappedDto);
            } catch (Exception e) {
                System.err.println("Skipping ID: " + dispatchDeliveryDTO.getId() + " due to error: " + e.getMessage());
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
        toDate = Objects.requireNonNullElse(toDate, fromDate).toLocalDate().atTime(23, 59, 59);

        List<Long> resolvedMillIds;
        if (cron) {
            resolvedMillIds = Objects.requireNonNullElse(millIds, List.of());
        } else {
            boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            if (isAdmin) {
                resolvedMillIds = millRepo.findAllByDeletedFalse().stream().map(Mill::getId).toList();
            } else {
                resolvedMillIds = userAuthProvider.getUserDetails().getMills();
            }
        }

        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(resolvedMillIds, List.of()));
        List<DispatchDelivery> entities = dispatchDeliveryRepo
                .findAllByCreatedAtBetweenAndMillIdsInAndDeletedFalse(fromDate, toDate, millsJson);

        if (cron && entities.isEmpty() && resolvedMillIds != null && !resolvedMillIds.isEmpty()) {
            log.warn("No dispatch deliveries found via mill JSON filter for mills {} between {} and {}. Falling back to date-only query.",
                    resolvedMillIds, fromDate, toDate);
            entities = dispatchDeliveryRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate).stream()
                    .filter(entity -> matchesDispatchDeliveryMill(entity, resolvedMillIds))
                    .toList();
        }

        return entities.stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    @SneakyThrows
    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDateWithoutMillFilter(LocalDateTime fromDate, LocalDateTime toDate) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate).toLocalDate().atTime(23, 59, 59);
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate).stream()
                .map(this::mapFromDispatchDeliveryEntity)
                .toList();
    }

    private boolean matchesDispatchDeliveryMill(DispatchDelivery dispatch, List<Long> millIds) {
        if (millIds == null || millIds.isEmpty()) {
            return true;
        }
        if (dispatch.getAssociatedMillIds() != null
                && dispatch.getAssociatedMillIds().stream().anyMatch(millIds::contains)) {
            return true;
        }
        if (dispatch.getProductSaudaResponseId() == null) {
            return false;
        }
        return productSaudaResponseRepo.findById(dispatch.getProductSaudaResponseId())
                .map(sauda -> {
                    if (sauda.getAssociatedMillIds() != null
                            && sauda.getAssociatedMillIds().stream().anyMatch(millIds::contains)) {
                        return true;
                    }
                    return purchaseOrderInformationRepo.findByProductSaudaResponseId(sauda.getId())
                            .map(poi -> poi.getAssociatedMillIds() != null
                                    && poi.getAssociatedMillIds().stream().anyMatch(millIds::contains))
                            .orElse(false);
                })
                .orElse(false);
    }

    public void initDispatchWeight(DispatchDelivery dispatchDelivery) {
        if (dispatchDelivery.getId() == null) {
            dispatchDeliveryRepo.save(dispatchDelivery);
        }
        dispatchWeightService.createEmptyDispatchWeight(dispatchDelivery.getId());
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param dispatchType The DispatchDelivery entity to map.
     */
    @Async
    public void sendOrderDispatchNotification(ProductSaudaResponse data, DeliveryType deliveryType, DispatchType dispatchType, DispatchDeliveryDTO dto) {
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
            log.error("Error in sending order dispatch notification to sale head: {}", e.getMessage());
        }
    }

    /**
     * Maps a DispatchDelivery entity to a DispatchDeliveryDTO.
     *
     * @param dispatchType The DispatchDelivery entity to map.
     */
    @Async
    public void sendOrderDispatchNotificationSalesExecutive(ProductSaudaResponse data, DeliveryType deliveryType, DispatchType dispatchType, DispatchDeliveryDTO dto) {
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
            log.error("Error in sending order dispatch notification sale executive: {}", e.getMessage());
        }
    }

    private ValidRequest isValidDispatchRequest(
            DispatchDeliveryDTO dispatchDeliveryDTO,
            ProductSaudaResponse productSaudaResponse
    ) throws InvalidArgumentException {
        // 1. Delivered so far
        Map<Long, BigDecimal> alreadyDelivered = getDeliveredQuantityByProduct(productSaudaResponse.getId());

        // 2. Grouped order amounts, for completeness
        Map<Long, BigDecimal> pendingQtyByProduct = productSaudaResponseRepo
                .findAllGroupedProductQuantitiesBySaudaResponseId(productSaudaResponse.getId())
                .stream()
                .collect(Collectors.toMap(
                        ProductQuantity::productId,
                        pq -> {
                            BigDecimal delivered = alreadyDelivered.getOrDefault(pq.productId(), BigDecimal.ZERO);
                            BigDecimal orderedBags = resolveOrderedQuantityInBags(pq);
                            BigDecimal pending = orderedBags.subtract(delivered);
                            return pending.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : pending;
                        }
                ));

        // 3. This-request: ProductId to total requested qty
        Map<Long, BigDecimal> requestQtyByProduct = new HashMap<>();
        for (DeliveryLogDTO log : dispatchDeliveryDTO.getDeliveryLog()) {
            for (DispatchProductsRecordDTO rec : log.getDispatchProducts()) {
                requestQtyByProduct.merge(rec.getProductId(), rec.getQuantity(), BigDecimal::add);
            }
        }

        boolean allMatch = true;
        boolean partialDispatch = false;

        // 4. Standard partial check: under-request on available to deliver
        for (Map.Entry<Long, BigDecimal> entry : requestQtyByProduct.entrySet()) {
            Long pid = entry.getKey();
            BigDecimal reqQty = entry.getValue();

            BigDecimal pendingQty = pendingQtyByProduct.get(pid);
            // For business safety, pendingQty null means not an order product
            if (pendingQty == null) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.product.notFound.message", null));
            }
            if (reqQty.compareTo(pendingQty) > 0) {
                log.warn(
                        "Dispatch quantity exceeds sauda balance for productId={}: requested={}, pending={}, orderedBags={}, alreadyDispatched={}",
                        pid, reqQty, pendingQty, pendingQty.add(alreadyDelivered.getOrDefault(pid, BigDecimal.ZERO)),
                        alreadyDelivered.getOrDefault(pid, BigDecimal.ZERO));
                throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.quantity.exceeds.message", null));
            }
            // 5. SPECIAL LOGIC: request quantity < already delivered triggers partial
            BigDecimal deliveredQty = alreadyDelivered.getOrDefault(pid, BigDecimal.ZERO);
            if (reqQty.compareTo(deliveredQty) < 0) {
                partialDispatch = true;
            }
            // Also, if request is not filling remaining qty, could also count as partial (business-specific)
            if (reqQty.compareTo(pendingQty) < 0) {
                partialDispatch = true;
            }
        }

        // 6. SPECIAL LOGIC: If any delivered product is missing in the request, also partial
        for (Long deliveredProductId : alreadyDelivered.keySet()) {
            if (!requestQtyByProduct.containsKey(deliveredProductId)) {
                partialDispatch = true;
                break;
            }
        }

        // 7. allMatch: only if no product over-dispatched and all present
        for (Long reqProdId : requestQtyByProduct.keySet()) {
            if (!pendingQtyByProduct.containsKey(reqProdId)) {
                allMatch = false;
                break;
            }
        }

        return new ValidRequest(allMatch, partialDispatch);
    }


    /**
     * Resolves booked sauda quantity in bags for dispatch validation.
     * Matches challan display logic: uses {@code quantityPerBag} plus quintal-derived bags when lines are booked in quintal.
     */
    private BigDecimal resolveOrderedQuantityInBags(ProductQuantity pq) {
        if (pq == null || pq.productId() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal bags = Objects.requireNonNullElse(pq.quantityPerBag(), BigDecimal.ZERO);
        BigDecimal quintal = Objects.requireNonNullElse(pq.quantityPerQuintal(), BigDecimal.ZERO);
        if (quintal.compareTo(BigDecimal.ZERO) <= 0) {
            return bags;
        }
        BigDecimal bagsFromQuintal = productBagMappingRepo.findByIdAndDeletedFalse(pq.productId())
                .or(() -> productBagMappingRepo.findById(pq.productId()))
                .map(mapping -> {
                    Double bagWeight = mapping.getBagWeight();
                    if (bagWeight == null || bagWeight <= 0) {
                        return quintal;
                    }
                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getBagValueFromQuintal(quintal, bw, npu);
                })
                .orElse(quintal);
        return bags.add(bagsFromQuintal);
    }

    private Map<Long, BigDecimal> getDeliveredQuantityByProduct(Long productSaudaResponseId) {
        // 1. Fetch all non-deleted DispatchDeliveries for the given SaudaResponse
        List<DispatchDelivery> dispatchDeliveries =
                dispatchDeliveryRepo.findAllByProductSaudaResponseIdAndDeletedFalse(productSaudaResponseId);

        // 2. Prepare an accumulator map
        Map<Long, BigDecimal> deliveredQuantityByProduct = new HashMap<>();

        // 3. For each delivery, fetch delivery logs, then dispatch products, and sum up per product
        for (DispatchDelivery delivery : dispatchDeliveries) {
            List<DeliveryLog> deliveryLogs = deliveryLogRepo.findAllByDispatchDeliveryId(delivery.getId());
            if (deliveryLogs.isEmpty()) continue;

            List<Long> deliveryLogIds = deliveryLogs.stream()
                    .map(DeliveryLog::getId)
                    .toList();

            List<DispatchProductsRecord> productsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(deliveryLogIds);

            for (DispatchProductsRecord record : productsRecords) {
                // Defensive null checks
                Long productId = record.getProductId();
                BigDecimal qty = record.getQuantity() != null ? record.getQuantity() : BigDecimal.ZERO;

                deliveredQuantityByProduct.merge(productId, qty, BigDecimal::add);
            }
        }
        return deliveredQuantityByProduct;
    }


    private record ValidRequest(boolean allMatch, boolean partialDispatch) {
    }
}

