/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.challan;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.challan.BatchUpdateChallanItemUnitPriceRequest;
import com.upheadmanagment.millmitra.dto.request_response.challan.ChallanItemDTO;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.dto.request_response.challan.UpdateChallanItemRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.OpenSalesSauda;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.OpenSalesSaudaRepo;
import com.upheadmanagment.millmitra.repository.setting.OutsourceMainProductRepo;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.challan.ChallanDeliveredQuantityAllocator.ChallanLine;
import com.upheadmanagment.millmitra.service.inventory.OutsourceProductStockService;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryChallanService extends BaseService {
    private static final String FEATURE_OUTSOURCE_STOCK_LIFECYCLE = "feature.outsource_stock.lifecycle.enabled";

    private final DeliveryChallanRepo deliveryChallanRepo;
    private final ChallanItemRepo challanItemRepo;
    private final OpenSalesSaudaRepo openSalesSaudaRepo;
    private final SalesSaudaHelper salesSaudaHelper;
    private final OutsourceProductStockService outsourceProductStockService;
    private final OutsourceMainProductRepo outsourceMainProductRepo;
    private final FeatureSource featureSource;

    @Transactional
    public DeliveryChallanDTO createChallan(DeliveryChallanDTO dto) throws InvalidArgumentException {
        DeliveryChallan challan = new DeliveryChallan();
        challan.setSaudaId(dto.getSaudaId());
        challan.setSaudaNumber(null);
        challan.setMillId(dto.getMillId());
        challan.setChallanDate(dto.getChallanDate() != null ? dto.getChallanDate() : LocalDateTime.now());
        challan.setTotalQuantity(dto.getTotalQuantity());
        challan.setTotalAmount(dto.getTotalAmount());
        challan.setGlobalQuantity(dto.getGlobalQuantity());
        challan.setStatus(DispatchStatus.PENDING);
        challan.setNotifiedToDispatcher(false);
        challan.setRemarks(dto.getRemarks());

        // --- Cumulative Quantity Validation (all values normalised to Quintal) ---
        // challan.totalQuantity and the sauda's totalQuantity are both the canonical Quintal
        // figure; we compare in Quintal (summing item quantityToDispatch) to avoid unit mismatch.
        BigDecimal saudaTotalQtyQuintal = BigDecimal.ZERO;
        Optional<OpenSalesSauda> openSaudaOpt = openSalesSaudaRepo.findByPurchaseOrderInformationIdAndDeletedFalse(dto.getSaudaId());
        if (openSaudaOpt.isPresent()) {
            saudaTotalQtyQuintal = Objects.requireNonNullElse(openSaudaOpt.get().getTotalQuantity(), BigDecimal.ZERO);
        } else {
            // For Direct Sauda, sum the per-product Quintal quantities.
            saudaTotalQtyQuintal = directSaudaProductRepo.findAllByPurchaseOrderInformationIdIdAndDeletedFalse(dto.getSaudaId())
                    .stream()
                    .map(DirectSaudaProduct::getProductQuantityPerQuintal)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        // Quantity already dispatched on this sauda (Quintal), excluding cancelled/deleted challans.
        BigDecimal alreadyChallanedQuintal = challanItemRepo.findAllByChallanSaudaId(dto.getSaudaId()).stream()
                .map(ci -> Objects.requireNonNullElse(ci.getQuantityToDispatch(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Quantity requested in this challan (Quintal).
        BigDecimal newChallanQuintal = dto.getItems() == null ? BigDecimal.ZERO
                : dto.getItems().stream()
                .map(this::resolveDtoItemQuantityInQuintal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPlanned = alreadyChallanedQuintal.add(newChallanQuintal);

        if (saudaTotalQtyQuintal.compareTo(BigDecimal.ZERO) > 0 && totalPlanned.compareTo(saudaTotalQtyQuintal) > 0) {
            log.warn("Challan creation failed: Cumulative quantity {} (quintal) exceeds Sauda quantity {} (quintal)", totalPlanned, saudaTotalQtyQuintal);
            throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.quantity.exceeds.message", null));
        }

        // Generate Challan Number
        long count = deliveryChallanRepo.count();
        String year = String.valueOf(Year.now().getValue());
        String sequence = String.format("%06d", count + 1);
        challan.setChallanNumber("DC-" + year + "-" + sequence);

        final DeliveryChallan savedChallan = deliveryChallanRepo.save(challan);

        if (dto.getItems() != null && !dto.getItems().isEmpty()) {

            // ── Is this an open sauda? ────────────────────────────────────────────────
            Optional<OpenSalesSauda> openSalesSaudaOpt = openSalesSaudaRepo
                    .findByPurchaseOrderInformationIdAndDeletedFalse(dto.getSaudaId());
            boolean isOpenSauda = openSalesSaudaOpt.isPresent();

            // Load PO once (needed only for creating new products on an open sauda)
            PurchaseOrderInformation poi = isOpenSauda
                    ? purchaseOrderInformationRepo.findByIdAndDeletedFalse(dto.getSaudaId()).orElse(null)
                    : null;

            // ── Pre-fetch existing DirectSaudaProducts (null saudaItemIds excluded) ──
            Map<Long, DirectSaudaProduct> existingProducts = directSaudaProductRepo.findAllById(
                    dto.getItems().stream()
                            .map(ChallanItemDTO::getSaudaItemId)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList())
            ).stream().collect(Collectors.toMap(DirectSaudaProduct::getId, p -> p));

            // ── Build ChallanItem list ────────────────────────────────────────────────
            List<ChallanItem> items = new ArrayList<>();
            for (ChallanItemDTO itemDto : dto.getItems()) {
                DirectSaudaProduct saudaProduct;

                if (itemDto.getSaudaItemId() == null) {
                    // ── Open-sauda branch: dynamically add the product to the sauda ──
                    if (!isOpenSauda || poi == null) {
                        log.warn("saudaItemId is null but sauda {} is not an open sauda – item skipped (productId={})",
                                dto.getSaudaId(), itemDto.getProductId());
                        continue;
                    }
                    saudaProduct = createNewDirectSaudaProduct(poi, itemDto);
                } else {
                    saudaProduct = existingProducts.get(itemDto.getSaudaItemId());
                    if (saudaProduct == null) {
                        log.warn("DirectSaudaProduct not found for saudaItemId: {}", itemDto.getSaudaItemId());
                        continue;
                    }
                }

                ChallanItem item = new ChallanItem();
                item.setDeliveryChallan(savedChallan);
                item.setSaudaItemId(saudaProduct.getId());
                ResolvedUnitPrices initialPrices = resolveInitialUnitPrices(itemDto, saudaProduct);
                findProductBagMapping(saudaProduct.getProductId()).ifPresentOrElse(mapping -> {
                            item.setProductName(productHelper.buildSku(mapping));
                            resolveAndSetQuantities(item, itemDto, mapping);
                            resolveAndSetUnitPrices(item, initialPrices.quintalPrice(), initialPrices.bagPrice(), mapping);
                        }, () -> {
                            item.setQuantityToDispatch(itemDto.getQuantityToDispatch());
                            item.setQuantityToDispatchInBags(itemDto.getQuantityToDispatchInBags());
                            applyUnitPricesWithoutMapping(item, initialPrices);
                        });
                item.setActualDeliveredQuantity(BigDecimal.ZERO);
                items.add(item);
            }

            challanItemRepo.saveAll(items);
            recalculateChallanTotals(savedChallan);

            if (featureSource.isEnabled(FEATURE_OUTSOURCE_STOCK_LIFECYCLE)) {
                for (ChallanItem challanItem : items) {
                    DirectSaudaProduct saudaProduct = existingProducts.get(challanItem.getSaudaItemId());
                    if (saudaProduct == null) {
                        saudaProduct = directSaudaProductRepo.findById(challanItem.getSaudaItemId()).orElse(null);
                    }
                    if (saudaProduct == null || saudaProduct.getOutsourceMainProductId() == null) {
                        continue;
                    }
                    BigDecimal inwardQuantityInBags = Objects.requireNonNullElse(challanItem.getQuantityToDispatchInBags(), BigDecimal.ZERO);
                    if (BigDecimal.ZERO.compareTo(inwardQuantityInBags) == 0) {
                        continue;
                    }
                    try {
                        outsourceProductStockService.updatePurchaseInward(
                                saudaProduct.getOutsourceMainProductId(),
                                inwardQuantityInBags,
                                Objects.requireNonNullElse(savedChallan.getChallanDate(), LocalDateTime.now())
                        );
                    } catch (EntityNotFoundException e) {
                        log.warn("Skipping outsource stock inward for saudaItemId={} due to missing outsource product: {}",
                                challanItem.getSaudaItemId(), e.getMessage());
                    }
                }
            }

            // NOTE: Challan creation must NOT change the sauda's officerStatus. The officer status
            // transitions to DISPATCHED only when an actual dispatch is performed and the cumulative
            // delivered quantity reaches the sauda target (handled in DispatchDeliveryService). A
            // creating-time booking against an open/direct sauda leaves officerStatus untouched, so
            // partial dispatches keep it SCHEDULED until the target quantity is achieved.
        }

        return mapToDTO(savedChallan, null);
    }

    /**
     * Creates and persists a new {@link DirectSaudaProduct} on the given open sauda's
     * {@link PurchaseOrderInformation}.  The product type (BAG / QUINTAL) is resolved
     * from {@link ProductBagMapping#getBagWeight()}: a weight &gt; 0 means BAG.
     *
     * <p><b>Priority rule:</b> {@code quantityToDispatchInBags} takes priority over
     * {@code quantityToDispatch} (Quintal).  If only {@code quantityToDispatch} is
     * provided it is treated as Quintal and the bag count is derived from it.
     * Both fields are always populated so that {@code subTrackDeliveredQuantity} produces
     * the correct Sauda Outstanding values.
     */
    private DirectSaudaProduct createNewDirectSaudaProduct(PurchaseOrderInformation poi,
                                                           ChallanItemDTO itemDto) {
        ProductBagMapping pbm = productBagMappingRepo.findById(itemDto.getProductId()).orElse(null);
        double bagWeightDouble = (pbm != null && pbm.getBagWeight() != null) ? pbm.getBagWeight() : 0.0;
        boolean isBag = bagWeightDouble > 0;
        BigDecimal bw = isBag ? BigDecimal.valueOf(bagWeightDouble) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        BigDecimal qtyInBags;
        BigDecimal qtyInQuintal;

        if (isBag) {
            if (itemDto.getQuantityToDispatchInBags() != null) {
                // quantityToDispatchInBags has priority
                qtyInBags = itemDto.getQuantityToDispatchInBags();
                qtyInQuintal = salesSaudaHelper.getQuintalValueFromBag(qtyInBags, bw, npu);
            } else if (itemDto.getQuantityToDispatch() != null) {
                // only quintal provided – derive bags
                qtyInQuintal = itemDto.getQuantityToDispatch();
                qtyInBags = salesSaudaHelper.getBagValueFromQuintal(qtyInQuintal, bw, npu);
            } else {
                qtyInBags = BigDecimal.ZERO;
                qtyInQuintal = BigDecimal.ZERO;
            }
        } else {
            // QUINTAL-type product – quantityToDispatch is the canonical value
            qtyInQuintal = itemDto.getQuantityToDispatch() != null
                    ? itemDto.getQuantityToDispatch()
                    : itemDto.getQuantityToDispatchInBags(); // fallback
            qtyInBags = itemDto.getQuantityToDispatchInBags();
        }

        DirectSaudaProduct dsp = DirectSaudaProduct.builder()
                .purchaseOrderInformationId(poi)
                .productId(itemDto.getProductId())
                .outsourceMainProductId(itemDto.getOutsourceMainProductId())
                .unitPricePerQuintal(itemDto.getUnitPrice())
                .type(isBag ? "BAG" : "QUINTAL")
                .productQuantityPerBag(qtyInBags)
                .productQuantityPerQuintal(qtyInQuintal)   // always store quintal value
                .freightAmount(BigDecimal.ZERO)
                .additionalAmount(BigDecimal.ZERO)
                .build();

        DirectSaudaProduct saved = directSaudaProductRepo.save(dsp);
        log.info("Open sauda {}: created new DirectSaudaProduct id={} for productId={}",
                poi.getId(), saved.getId(), itemDto.getProductId());
        return saved;
    }

    /**
     * Resolves and sets {@code quantityToDispatch} (Quintal) and {@code quantityToDispatchInBags}
     * on a {@link ChallanItem} according to the following priority rules:
     * <ol>
     *   <li>If {@code itemDto.quantityToDispatchInBags} is provided <b>(higher priority)</b>:
     *       stores it and auto-calculates {@code quantityToDispatch} (Quintal) from it.</li>
     *   <li>If only {@code itemDto.quantityToDispatch} (Quintal) is provided:
     *       stores it and auto-calculates {@code quantityToDispatchInBags} from it.</li>
     *   <li>If both are provided: {@code quantityToDispatchInBags} wins and
     *       {@code quantityToDispatch} is recalculated from bags based on the product mapping.</li>
     *   <li>QUINTAL-type products (no bag weight): stores values as-is, no conversion applied.</li>
     * </ol>
     *
     * @param item    the {@link ChallanItem} entity being built
     * @param itemDto the incoming {@link ChallanItemDTO} from the request
     * @param mapping the resolved {@link com.upheadmanagment.millmitra.entity.settings.ProductBagMapping}
     */
    private void resolveAndSetQuantities(ChallanItem item, ChallanItemDTO itemDto,
                                         com.upheadmanagment.millmitra.entity.settings.ProductBagMapping mapping) {
        boolean hasBagWeight = mapping.getBagWeight() != null && mapping.getBagWeight() > 0;
        BigDecimal bw = hasBagWeight ? BigDecimal.valueOf(mapping.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;

        BigDecimal inBags = itemDto.getQuantityToDispatchInBags();
        BigDecimal inQuintal = itemDto.getQuantityToDispatch();

        if (hasBagWeight) {
            if (inBags != null) {
                // quantityToDispatchInBags has priority – recalculate quintal from bags
                item.setQuantityToDispatchInBags(inBags);
                item.setQuantityToDispatch(salesSaudaHelper.getQuintalValueFromBag(inBags, bw, npu));
            } else if (inQuintal != null) {
                // only quintal provided – calculate bags from quintal
                item.setQuantityToDispatch(inQuintal);
                item.setQuantityToDispatchInBags(salesSaudaHelper.getBagValueFromQuintal(inQuintal, bw, npu));
            }
            // both null → nothing set; entity validation will catch nullable=false constraint
        } else {
            // QUINTAL-type product (no bag weight) – store as-is, no conversion
            item.setQuantityToDispatch(inQuintal);
            item.setQuantityToDispatchInBags(inBags);
        }
    }


    public DeliveryChallanDTO getChallan(Long id) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));
        PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
        return mapToDTO(challan, purchaseOrderInformation);
    }

    public DeliveryChallanDTO getChallan(Long id, boolean bagOnly) throws EntityNotFoundException {
        return applyQuantityView(getChallan(id), bagOnly);
    }

    @Transactional
    public DeliveryChallanDTO updateChallanItem(Long challanId, Long itemId, UpdateChallanItemRequest request) throws EntityNotFoundException, InvalidArgumentException {
        DeliveryChallan challan = deliveryChallanRepo.findById(challanId)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + challanId));
        ChallanItem item = challanItemRepo.findByIdAndDeliveryChallanIdAndDeletedFalse(itemId, challanId)
                .orElseThrow(() -> new EntityNotFoundException("Challan Item not found with id: " + itemId));

         if (request.getUnitPrice() != null || request.getUnitPriceInBags() != null) {
             applyChallanItemUnitPriceUpdate(item, request.getUnitPrice(), request.getUnitPriceInBags());
         }

         if (request.getQuantityToDispatch() != null || request.getQuantityToDispatchInBags() != null) {
             applyChallanItemQuantityUpdate(item, request.getQuantityToDispatch(), request.getQuantityToDispatchInBags());
             assertChallanItemQuantityWithinDelivered(item);
         }

         challanItemRepo.save(item);
         recalculateChallanTotals(challan);

         // ── Auto-update status: if all items fully delivered, mark as DISPATCHED ──
         updateChallanStatusIfFullyDispatched(challan);

         PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
         return mapToDTO(challan, poi);
     }

    @Transactional
    public DeliveryChallanDTO removeChallanItem(Long challanId, Long itemId) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(challanId)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + challanId));
        salesSaudaHelper.assertSaudaEditableByPurchaseOrderId(challan.getSaudaId());
        ChallanItem item = challanItemRepo.findByIdAndDeliveryChallanIdAndDeletedFalse(itemId, challanId)
                .orElseThrow(() -> new EntityNotFoundException("Challan Item not found with id: " + itemId));
        item.setDeleted(true);
        challanItemRepo.save(item);
        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
        return mapToDTO(challan, poi);
    }

    @Transactional
    public DeliveryChallanDTO cancelChallan(Long id) throws EntityNotFoundException, InvalidArgumentException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));

        if (challan.getStatus() == DispatchStatus.CANCELLED) {
            throw new InvalidArgumentException("Challan is already cancelled.");
        }
        if (challan.getStatus() == DispatchStatus.DISPATCHED) {
            throw new InvalidArgumentException("Cannot cancel a dispatched challan.");
        }

        challan.setStatus(DispatchStatus.CANCELLED);

        // Keep deleted = false so it can still be seen in histories if needed,
        // but its status prevents it from affecting totals.
        deliveryChallanRepo.save(challan);

        List<ChallanItem> items = challanItemRepo.findByDeliveryChallanIdAndDeletedFalse(challan.getId());
        
        if (featureSource.isEnabled(FEATURE_OUTSOURCE_STOCK_LIFECYCLE)) {
            for (ChallanItem challanItem : items) {
                DirectSaudaProduct saudaProduct = directSaudaProductRepo.findById(challanItem.getSaudaItemId()).orElse(null);
                if (saudaProduct == null || saudaProduct.getOutsourceMainProductId() == null) {
                    continue;
                }
                BigDecimal inwardQuantityInBags = Objects.requireNonNullElse(challanItem.getQuantityToDispatchInBags(), BigDecimal.ZERO);
                if (BigDecimal.ZERO.compareTo(inwardQuantityInBags) == 0) {
                    continue;
                }
                try {
                    // Reverse the inward stock addition by using a negative value
                    outsourceProductStockService.updatePurchaseInward(
                            saudaProduct.getOutsourceMainProductId(),
                            inwardQuantityInBags.negate(),
                            Objects.requireNonNullElse(challan.getChallanDate(), LocalDateTime.now())
                    );
                } catch (EntityNotFoundException e) {
                    log.warn("Skipping outsource stock inward reversal for saudaItemId={} due to missing outsource product: {}",
                            challanItem.getSaudaItemId(), e.getMessage());
                }
            }
        }


        // Check if we need to revert the Sauda from DISPATCHED to ACCEPT
        Optional<OpenSalesSauda> openSalesSaudaOpt = openSalesSaudaRepo.findByPurchaseOrderInformationIdAndDeletedFalse(challan.getSaudaId());
        if (openSalesSaudaOpt.isPresent() && openSalesSaudaOpt.get().getTotalQuantity() != null) {
            // Re-calculate the dispatched amount. Since we changed the status to CANCELLED,
            // sumTotalQuantityBySaudaId will now exclude this challan's totalQuantity.
            BigDecimal totalDispatched = deliveryChallanRepo.sumTotalQuantityBySaudaId(challan.getSaudaId());
            if (totalDispatched.compareTo(openSalesSaudaOpt.get().getTotalQuantity()) < 0) {
                PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
                if (poi != null && poi.getProductSaudaResponseId() != null) {
                    productSaudaResponseRepo.findById(poi.getProductSaudaResponseId())
                            .ifPresent(psr -> {
                                if (psr.getOfficerStatus() == ProductResponse.DISPATCHED) {
                                    psr.setOfficerStatus(ProductResponse.ACCEPT);
                                    productSaudaResponseRepo.save(psr);
                                }
                            });
                }
            }
        }

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
        return mapToDTO(challan, poi);
    }


    /**
     * Core list method. All parameters are optional:
     * <ul>
     *   <li>{@code requestDate} – when provided, restricts results to that calendar day;
     *       when {@code null}, no date filter is applied.</li>
     *   <li>{@code query} – free-text search matched against challan number and sauda number.</li>
     *   <li>{@code saudaId} – filters challans belonging to a specific sauda (PurchaseOrderInformation ID).</li>
     * </ul>
     */
    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, String query, String saudaId, Long poId, boolean excludePushed) {
        return getAllChallans(requestDate, null, null, query, saudaId, poId, excludePushed);
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, LocalDateTime fromDate, LocalDateTime toDate, String query, String saudaId, Long poId, boolean excludePushed) {
        final String searchParam = (query != null && !query.isBlank()) ? query.trim() : null;
        LocalDateTime resolvedFromDate = fromDate;
        LocalDateTime resolvedToDate = toDate;

        if (resolvedFromDate == null && resolvedToDate == null && requestDate != null) {
            resolvedFromDate = requestDate.toLocalDate().atStartOfDay();
            resolvedToDate = requestDate.toLocalDate().atTime(LocalTime.MAX);
        } else {
            if (resolvedFromDate == null && resolvedToDate != null) {
                resolvedFromDate = resolvedToDate.toLocalDate().atStartOfDay();
            }
            if (resolvedToDate == null && resolvedFromDate != null) {
                resolvedToDate = resolvedFromDate.toLocalDate().atTime(LocalTime.MAX);
            }
        }

        if (resolvedFromDate != null && resolvedToDate != null && resolvedToDate.isBefore(resolvedFromDate)) {
            LocalDateTime temp = resolvedFromDate;
            resolvedFromDate = resolvedToDate;
            resolvedToDate = temp;
        }

        // Mill scoping: restrict to current user's mills unless ADMIN has no mills set.
        String millsJson = null;
        try {
            boolean isAdmin = userAuthProvider.getUserDetails() != null
                    && userAuthProvider.getUserDetails().getRoles() != null
                    && userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            List<Long> mills = userAuthProvider.getUserDetails() != null ? userAuthProvider.getUserDetails().getMills() : null;
            if (!isAdmin || (mills != null && !mills.isEmpty())) {
                millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(mills, List.of()));
            }
        } catch (Exception ignored) {
            millsJson = null;
        }

        List<DeliveryChallan> challans = deliveryChallanRepo.searchWithFilters(
                searchParam,
                resolvedFromDate,
                resolvedToDate,
                saudaId,
                poId,
                excludePushed,
                millsJson
        );

        return challans.stream().map(challan -> {
            PurchaseOrderInformation poi = purchaseOrderInformationRepo
                    .findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
            return mapToDTO(challan, poi);
        }).collect(Collectors.toList());
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, LocalDateTime fromDate, LocalDateTime toDate, String query, boolean bagOnly, String saudaId, Long poId, boolean excludePushed) {
        return getAllChallans(requestDate, fromDate, toDate, query, saudaId, poId, excludePushed).stream()
                .map(dto -> applyQuantityView(dto, bagOnly))
                .toList();
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, String query, boolean bagOnly, String saudaId, Long poId, boolean excludePushed) {
        return getAllChallans(requestDate, null, null, query, bagOnly, saudaId, poId, excludePushed);
    }

    /**
     * Backward-compatible overload used by {@link #exportChallansToExcel}.
     */
    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, String query) {
        return getAllChallans(requestDate, null, null, query, null, null, false);
    }

    /**
     * Apply quantity view based on bagOnly flag.
     * If bagOnly is true and there are items with quantities to dispatch,
     * adjust quantities based on delivered amounts.
     */
    private DeliveryChallanDTO applyQuantityView(DeliveryChallanDTO dto, boolean bagOnly) {
        if (!bagOnly || dto == null || dto.getItems() == null) {
            return dto;
        }
        // When bagOnly is true, set quantityToDispatch to null (only show bags)
        dto.getItems().forEach(item -> item.setQuantityToDispatch(null));
        return dto;
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, String query, boolean bagOnly) {
        return getAllChallans(requestDate, null, null, query, bagOnly, null, null, false);
    }

    @Transactional
    public DeliveryChallanDTO notifyDispatcher(Long id) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));
        challan.setNotifiedToDispatcher(true);
        challan.setDispatcherNotifiedAt(LocalDateTime.now());
        // Logic to send actual notification (e.g. Firebase) can be added here
        return mapToDTO(deliveryChallanRepo.save(challan), null);
    }

    private DeliveryChallanDTO mapToDTO(DeliveryChallan challan, PurchaseOrderInformation purchaseOrderInformation) {
        List<ChallanItem> items = challanItemRepo.findByDeliveryChallanIdAndDeletedFalse(challan.getId());
        Map<Long, BigDecimal> actualDeliveredByChallanItemId = resolveActualDeliveredByChallanItemId(challan.getId(), items);
        DeliveryChallanDTO response = modelMapper.map(challan, DeliveryChallanDTO.class);
        if (response.getItems() == null) {
            response.setItems(new ArrayList<>());
        }

        items.forEach(item -> {
            ChallanItemDTO itemDTO = modelMapper.map(item, ChallanItemDTO.class);
            DirectSaudaProduct saudaProduct = directSaudaProductRepo.findById(item.getSaudaItemId()).orElse(null);
            if (saudaProduct != null) {
                itemDTO.setType(saudaProduct.getType());
                itemDTO.setProductId(saudaProduct.getProductId());
                itemDTO.setOutsourceMainProductId(saudaProduct.getOutsourceMainProductId());
                if (saudaProduct.getOutsourceMainProductId() != null) {
                    outsourceMainProductRepo.findByIdAndDeletedFalse(saudaProduct.getOutsourceMainProductId())
                            .ifPresent(product -> {
                                if (product.getProduct() != null) {
                                    itemDTO.setOutsourceProductName(product.getProduct().getProductName() + " " + product.getBagWeight() + " KG");
                                }
                            });
                }
                // Try to find product bag mapping (including deleted ones as fallback)
                productBagMappingRepo.findByIdAndDeletedFalse(saudaProduct.getProductId())
                        .or(() -> productBagMappingRepo.findById(saudaProduct.getProductId()))
                        .ifPresentOrElse(
                                productBagMapping ->
                                        itemDTO.setProductName(productBagMapping.getProduct().getProductName() + " " + BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " + massagesUtil.languageProcess("global.weight.name", null)),
                                () -> log.warn("ProductBagMapping not found for productId: {} (saudaItemId: {})", saudaProduct.getProductId(), item.getSaudaItemId())
                        );
            } else {
                log.warn("DirectSaudaProduct not found for saudaItemId: {}", item.getSaudaItemId());
            }
            // Fallback to productName from ChallanItem entity if not set from product mapping
            if (itemDTO.getProductName() == null && item.getProductName() != null) {
                itemDTO.setProductName(item.getProductName());
            }

            populateChallanItemPrices(item, itemDTO, saudaProduct);

            BigDecimal actualDelivered = item.getId() != null
                    ? actualDeliveredByChallanItemId.getOrDefault(
                    item.getId(),
                    ChallanDeliveredQuantityAllocator.nullSafe(item.getActualDeliveredQuantity()))
                    : ChallanDeliveredQuantityAllocator.nullSafe(item.getActualDeliveredQuantity());
            itemDTO.setActualDeliveredQuantity(actualDelivered);

            // ── Adjust Qty to Dispatch: if Qty to Dispatch > Delivered Qty, use Delivered Qty ──
            BigDecimal qtyToDispatch = Objects.requireNonNullElse(item.getQuantityToDispatchInBags(), BigDecimal.ZERO);

            if (actualDelivered.compareTo(BigDecimal.ZERO) > 0 && qtyToDispatch.compareTo(actualDelivered) > 0) {
                // If Qty to Dispatch > Delivered Qty, adjust Qty to Dispatch to match Delivered Qty
                itemDTO.setQuantityToDispatchInBags(actualDelivered);
                if (item.getQuantityToDispatch() != null) {
                    // Also adjust quintal quantity proportionally
                    BigDecimal adjustmentRatio = actualDelivered.divide(qtyToDispatch, 10, java.math.RoundingMode.HALF_UP);
                    itemDTO.setQuantityToDispatch(item.getQuantityToDispatch().multiply(adjustmentRatio));
                }
            }

            response.getItems().add(itemDTO);
        });

        if (purchaseOrderInformation != null) {
            productSaudaResponseRepo.findById(purchaseOrderInformation.getProductSaudaResponseId()).ifPresent(
                    saudaResponse -> response.setSaudaNumber(saudaResponse.getProductSaudaId())
            );
            PurchaseOrderInformationDTO poForm = super.mapFromDirectDispatchEntity(purchaseOrderInformation);
            openSalesSaudaRepo.findByPurchaseOrderInformationIdAndDeletedFalse(purchaseOrderInformation.getId())
                    .ifPresent(openSalesSauda -> {
                        poForm.setOpenSauda(true);
                        BigDecimal totalQuantity = openSalesSauda.getTotalQuantity();
                        poForm.setTotalQuantity(totalQuantity);
                        // Opposite rule: for open-sauda, totalQuantityInQuintals should mirror totalQuantity.
                        poForm.setTotalQuantityInQuintals(totalQuantity);
                    });

            BigDecimal dispatchedInQuintals = items.stream()
                    .map(i -> Objects.requireNonNullElse(i.getQuantityToDispatch(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal bookedInQuintals = Objects.requireNonNullElse(poForm.getTotalQuantityInQuintals(), BigDecimal.ZERO);
            if (poForm.isOpenSauda() && poForm.getTotalQuantity() != null && poForm.getType() != null) {
                bookedInQuintals = "BAG".equalsIgnoreCase(poForm.getType())
                        ? Objects.requireNonNullElse(poForm.getTotalQuantityInQuintals(), BigDecimal.ZERO)
                        : poForm.getTotalQuantity();
            }
            response.setDispatchedQuantityInQuintals(dispatchedInQuintals);
            response.setBalanceQuantityInQuintals(bookedInQuintals.subtract(dispatchedInQuintals).max(BigDecimal.ZERO));
            response.setPurchaseOrderInformation(poForm);
        }

        // Derive the challan totals from the items so the response is correct regardless of how the
        // stored columns were populated (legacy rows kept totalQuantity in BAGS).
        // Response convention: totalQuantity = total BAG quantity, totalQuantityInQuintal = total QUINTAL.
        BigDecimal challanTotalQuintal = items.stream()
                .map(this::resolveChallanItemQuantityInQuintal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal challanTotalBags = items.stream()
                .map(this::resolveChallanItemQuantityInBags)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setTotalQuantity(challanTotalBags);
        response.setTotalQuantityInQuintal(challanTotalQuintal);
        response.setGlobalQuantity(challanTotalBags);

        BigDecimal totalDelivered = items.stream()
                .map(i -> Objects.requireNonNullElse(i.getActualDeliveredQuantity(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setTotalDeliveredQuantity(totalDelivered);

        // Delivered quantity is tracked in BAGS, so the challan balance must be computed against
        // the BAG total (globalQuantity), not totalQuantity which is the canonical Quintal figure.
        response.setChallanBalanceQuantity(challanTotalBags.subtract(totalDelivered).max(BigDecimal.ZERO));

        return response;
    }

    // ── Excel Export ─────────────────────────────────────────────────────────────

    /**
     * Exports all Delivery Challans for the given date as an XLSX byte array.
     * Structure mirrors the standard challan list view: one row per item, challan-level
     * columns (A–J) merged vertically when a challan has more than one item.
     *
     * @param requestDate any date-time whose date portion is used as the filter date
     * @return XLSX file contents as a byte array
     */
    public byte[] exportChallansToExcel(LocalDateTime requestDate) throws IOException {
        List<DeliveryChallanDTO> challanDTOs = getAllChallans(requestDate, null);
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet("Delivery Challans");

            // ── Styles ────────────────────────────────────────────────────────────
            XSSFCellStyle headerStyle = workbook.createCellStyle();
            XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            headerStyle.setFont(boldFont);
            applyBorder(headerStyle);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            XSSFCellStyle dataStyle = workbook.createCellStyle();
            applyBorder(dataStyle);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            dataStyle.setWrapText(true);

            XSSFCellStyle centerStyle = workbook.createCellStyle();
            applyBorder(centerStyle);
            centerStyle.setAlignment(HorizontalAlignment.CENTER);
            centerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            XSSFCellStyle numStyle = workbook.createCellStyle();
            applyBorder(numStyle);
            numStyle.setAlignment(HorizontalAlignment.RIGHT);
            numStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            // ── Header row ────────────────────────────────────────────────────────
            String[] columns = {
                    "SL No.", "Challan Number", "Challan Date", "Sauda Number", "Status",
                    "Contact Name", "Mobile Number", "Address", "Delivery Type", "PO Number",
                    "Product Name", "Unit Price", "Qty to Dispatch"
            };

            XSSFRow headerRow = sheet.createRow(0);
            headerRow.setHeight((short) 520);
            for (int i = 0; i < columns.length; i++) {
                XSSFCell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // ── Data rows ─────────────────────────────────────────────────────────
            int rowNum = 1;
            int slNo = 1;

            for (DeliveryChallanDTO challan : challanDTOs) {
                List<ChallanItemDTO> items = challan.getItems();
                PurchaseOrderInformationDTO poi = challan.getPurchaseOrderInformation();

                // Extract challan-level values
                String contactName = poi != null ? Objects.requireNonNullElse(poi.getContactName(), "") : "";
                String mobileNumber = poi != null ? Objects.requireNonNullElse(poi.getMobileNumber(), "") : "";
                String address = poi != null ? Objects.requireNonNullElse(poi.getAddress(), "") : "";
                String deliveryType = poi != null && poi.getDeliveryType() != null ? poi.getDeliveryType().name() : "";
                String poNumber = poi != null && poi.getPurchaseOrderNumber() != null ? poi.getPurchaseOrderNumber() : "";
                String challanDate = challan.getChallanDate() != null ? challan.getChallanDate().format(dateFmt) : "";
                String saudaNumber = Objects.requireNonNullElse(challan.getSaudaNumber(), "");
                String status = challan.getStatus() != null ? challan.getStatus().name() : "";
                String challanNumber = Objects.requireNonNullElse(challan.getChallanNumber(), "");

                int itemCount = (items == null || items.isEmpty()) ? 0 : items.size();
                int totalRows = Math.max(itemCount, 1);
                int startRow = rowNum;

                for (int i = 0; i < totalRows; i++) {
                    XSSFRow row = sheet.createRow(rowNum++);
                    row.setHeight((short) 420);

                    ChallanItemDTO item = itemCount > 0 ? items.get(i) : null;

                    // Columns A–J (challan-level) — only populate on first item row
                    if (i == 0) {
                        createCell(row, 0, String.valueOf(slNo++), centerStyle);
                        createCell(row, 1, challanNumber, dataStyle);
                        createCell(row, 2, challanDate, centerStyle);
                        createCell(row, 3, saudaNumber, dataStyle);
                        createCell(row, 4, status, centerStyle);
                        createCell(row, 5, contactName, dataStyle);
                        createCell(row, 6, mobileNumber, dataStyle);
                        createCell(row, 7, address, dataStyle);
                        createCell(row, 8, deliveryType, centerStyle);
                        createCell(row, 9, poNumber, centerStyle);
                    } else {
                        for (int col = 0; col < 10; col++) {
                            createCell(row, col, "", dataStyle);
                        }
                    }

                    // Columns K–M (item-level)
                    if (item != null) {
                        createCell(row, 10, Objects.requireNonNullElse(item.getProductName(), ""), dataStyle);
                        createCell(row, 11,
                                item.getUnitPrice() != null ? "₹ " + BigDecimalFormat.format(item.getUnitPrice()) : "",
                                numStyle);
                        createCell(row, 12,
                                item.getQuantityToDispatchInBags() != null ? BigDecimalFormat.format(item.getQuantityToDispatchInBags()) + " Bags" : (
                                        item.getQuantityToDispatch() != null ? BigDecimalFormat.format(item.getQuantityToDispatch()) + " Quintal" : ""
                                ),
                                numStyle);
                    } else {
                        createCell(row, 10, "", dataStyle);
                        createCell(row, 11, "", dataStyle);
                        createCell(row, 12, "", dataStyle);
                    }
                }

                // Merge columns A–J vertically when a challan has more than one item row
                if (totalRows > 1) {
                    for (int col = 0; col < 10; col++) {
                        sheet.addMergedRegion(new CellRangeAddress(startRow, rowNum - 1, col, col));
                    }
                }
            }

            // Auto-size all columns
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    // ── Excel helpers ─────────────────────────────────────────────────────────────

    private void applyBorder(XSSFCellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void createCell(XSSFRow row, int col, String value, XSSFCellStyle style) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    @Transactional
    public Map<String, Object> batchUpdateChallanItemUnitPrice(Long challanId, BatchUpdateChallanItemUnitPriceRequest request) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(challanId)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + challanId));

        List<Map<String, Object>> updatedItems = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            for (BatchUpdateChallanItemUnitPriceRequest.BatchItemUnitPriceUpdate itemUpdate : request.getItems()) {
                try {
                    ChallanItem item = challanItemRepo.findByIdAndDeliveryChallanIdAndDeletedFalse(itemUpdate.getItemId(), challanId)
                            .orElseThrow(() -> new EntityNotFoundException("Challan Item not found with id: " + itemUpdate.getItemId()));

                    boolean updated = false;
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("itemId", itemUpdate.getItemId());

                    if (itemUpdate.getUnitPrice() != null || itemUpdate.getUnitPriceInBags() != null) {
                        BigDecimal previousQuintalPrice = item.getUnitPrice();
                        BigDecimal previousBagPrice = item.getUnitPriceInBags();
                        applyChallanItemUnitPriceUpdate(item, itemUpdate.getUnitPrice(), itemUpdate.getUnitPriceInBags());
                        updated = true;
                        result.put("previousUnitPrice", previousQuintalPrice);
                        result.put("previousUnitPriceInBags", previousBagPrice);
                        result.put("unitPrice", item.getUnitPrice());
                        result.put("unitPriceInBags", item.getUnitPriceInBags());
                    }

                    if (itemUpdate.getQuantityToDispatch() != null || itemUpdate.getQuantityToDispatchInBags() != null) {
                        updated = true;
                        applyChallanItemQuantityUpdate(item, itemUpdate.getQuantityToDispatch(), itemUpdate.getQuantityToDispatchInBags());
                        assertChallanItemQuantityWithinDelivered(item);
                        result.put("quantityToDispatch", item.getQuantityToDispatch());
                        result.put("quantityToDispatchInBags", item.getQuantityToDispatchInBags());
                    }

                    if (updated) {
                        challanItemRepo.save(item);
                        result.put("lineAmount", calculateChallanItemLineAmount(item));
                        successCount++;
                    }

                    result.put("status", "SUCCESS");
                    updatedItems.add(result);
                } catch (EntityNotFoundException | InvalidArgumentException e) {
                    failureCount++;
                    Map<String, Object> failure = new LinkedHashMap<>();
                    failure.put("itemId", itemUpdate.getItemId());
                    failure.put("error", e.getMessage());
                    failure.put("status", "FAILED");
                    updatedItems.add(failure);
                }
            }
        }

        ChallanTotals totals = recalculateChallanTotals(challan);
        updateChallanStatusIfFullyDispatched(challan);
        deliveryChallanRepo.findById(challanId).ifPresent(refreshed -> {
            challan.setStatus(refreshed.getStatus());
            challan.setTotalQuantity(refreshed.getTotalQuantity());
            challan.setTotalAmount(refreshed.getTotalAmount());
        });

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("challanId", challanId);
        response.put("totalRequested", request.getItems() != null ? request.getItems().size() : 0);
        response.put("successCount", successCount);
        response.put("failureCount", failureCount);
        response.put("totalQuantity", challan.getTotalQuantity());
        response.put("totalAmount", challan.getTotalAmount());
        response.put("status", challan.getStatus());
        response.put("updatedItems", updatedItems);
        return response;
    }

    /**
     * Resolves and sets {@code unitPrice} (quintal) and {@code unitPriceInBags} on a {@link ChallanItem}.
     * <p>
     * For bag-type products (positive bag weight), when only one price is supplied the other is derived.
     * When both are supplied, {@code unitPriceInBags} wins and quintal is recalculated — same priority as
     * {@link ChallanItemDTO#getUnitPriceInBags()}.
     */
    private void resolveAndSetUnitPrices(ChallanItem item, BigDecimal unitPriceQuintal, BigDecimal unitPriceInBags,
                                         ProductBagMapping mapping) {
        ResolvedUnitPrices resolved = deriveBothUnitPrices(unitPriceQuintal, unitPriceInBags, mapping);
        item.setUnitPrice(resolved.quintalPrice());
        item.setUnitPriceInBags(resolved.bagPrice());
    }

    /**
     * Derives the missing unit price when only quintal or only bag price is provided.
     * Bag price takes priority when both are non-null.
     */
    private ResolvedUnitPrices deriveBothUnitPrices(BigDecimal unitPriceQuintal, BigDecimal unitPriceInBags,
                                                    ProductBagMapping mapping) {
        boolean hasBagWeight = mapping.getBagWeight() != null && mapping.getBagWeight() > 0;
        if (!hasBagWeight) {
            return new ResolvedUnitPrices(unitPriceQuintal, unitPriceInBags);
        }
        BigDecimal bw = BigDecimal.valueOf(mapping.getBagWeight());
        BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
        if (unitPriceInBags != null) {
            return new ResolvedUnitPrices(
                    salesSaudaHelper.getQuintalPriceFromBagPrice(unitPriceInBags, bw, npu),
                    unitPriceInBags);
        }
        if (unitPriceQuintal != null) {
            return new ResolvedUnitPrices(
                    unitPriceQuintal,
                    salesSaudaHelper.getBagPriceFromQuintalPrice(unitPriceQuintal, bw, npu));
        }
        return new ResolvedUnitPrices(null, null);
    }

    private void applyUnitPricesWithoutMapping(ChallanItem item, ResolvedUnitPrices prices) {
        item.setUnitPrice(prices.quintalPrice());
        item.setUnitPriceInBags(prices.bagPrice());
    }

    /**
     * Resolves a request item's dispatch quantity in Quintal for the cumulative
     * sauda-balance check. Matches {@link #resolveAndSetQuantities}: when bags are
     * supplied they take priority over {@code quantityToDispatch}, including when
     * the UI sends {@code quantityToDispatch: 0} alongside valid bag counts.
     */
    private BigDecimal resolveDtoItemQuantityInQuintal(ChallanItemDTO itemDto) {
        if (itemDto == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal inBags = itemDto.getQuantityToDispatchInBags();
        if (inBags != null && inBags.compareTo(BigDecimal.ZERO) > 0) {
            return convertBagsToQuintalForValidation(inBags, itemDto);
        }
        BigDecimal inQuintal = itemDto.getQuantityToDispatch();
        if (inQuintal != null && inQuintal.compareTo(BigDecimal.ZERO) > 0) {
            return inQuintal;
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal convertBagsToQuintalForValidation(BigDecimal inBags, ChallanItemDTO itemDto) {
        return resolveProductBagMappingForValidation(itemDto)
                .map(mapping -> {
                    Double bagWeight = mapping.getBagWeight();
                    if (bagWeight == null || bagWeight <= 0) {
                        return inBags;
                    }
                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getQuintalValueFromBag(inBags, bw, npu);
                })
                .orElse(inBags);
    }

    /**
     * Prefer {@link DirectSaudaProduct#getProductId()} (ProductBagMapping id) via
     * {@code saudaItemId}; the request {@code productId} is often {@code products.id}.
     */
    private Optional<ProductBagMapping> resolveProductBagMappingForValidation(ChallanItemDTO itemDto) {
        if (itemDto.getSaudaItemId() != null) {
            Optional<ProductBagMapping> fromSaudaItem = directSaudaProductRepo.findById(itemDto.getSaudaItemId())
                    .map(DirectSaudaProduct::getProductId)
                    .flatMap(this::findProductBagMapping);
            if (fromSaudaItem.isPresent()) {
                return fromSaudaItem;
            }
        }
        return findProductBagMapping(itemDto.getProductId());
    }

    private Optional<ProductBagMapping> findProductBagMapping(Long productId) {
        if (productId == null) {
            return Optional.empty();
        }
        return productBagMappingRepo.findByIdAndDeletedFalse(productId)
                .or(() -> productBagMappingRepo.findById(productId));
    }

    private void applyChallanItemUnitPriceUpdate(ChallanItem item, BigDecimal unitPriceQuintal, BigDecimal unitPriceInBags) {
        Optional<ProductBagMapping> mapping = getProductBagMappingForItem(item);
        if (mapping.isPresent()) {
            resolveAndSetUnitPrices(item, unitPriceQuintal, unitPriceInBags, mapping.get());
        } else {
            if (unitPriceQuintal != null) {
                item.setUnitPrice(unitPriceQuintal);
            }
            if (unitPriceInBags != null) {
                item.setUnitPriceInBags(unitPriceInBags);
            }
        }
        syncSaudaProductUnitPrice(item);
    }

    private void syncSaudaProductUnitPrice(ChallanItem item) {
        directSaudaProductRepo.findById(item.getSaudaItemId()).ifPresent(sp -> {
            if (sp.getType() != null && sp.getType().equalsIgnoreCase("BAG")) {
                if (item.getUnitPriceInBags() != null) {
                    sp.setUnitPricePerQuintal(item.getUnitPriceInBags());
                    directSaudaProductRepo.save(sp);
                }
            } else if (item.getUnitPrice() != null) {
                sp.setUnitPricePerQuintal(item.getUnitPrice());
                directSaudaProductRepo.save(sp);
            }
        });
    }

    /**
     * Resolves quintal/bag prices for a challan line from the request and/or linked sauda product.
     * Request prices: only one field may be sent — the other is derived in {@link #deriveBothUnitPrices}.
     * When both are sent, bag price wins (quintal is recalculated later).
     * <p>
     * For BAG-type sauda lines, {@link DirectSaudaProduct#getUnitPricePerQuintal()} stores per-bag price
     * (same convention as {@link BaseService#mapFromDirectDispatchEntity}).
     */
    private ResolvedUnitPrices resolveInitialUnitPrices(ChallanItemDTO itemDto, DirectSaudaProduct saudaProduct) {
        if (itemDto.getUnitPriceInBags() != null) {
            return new ResolvedUnitPrices(null, itemDto.getUnitPriceInBags());
        }
        if (itemDto.getUnitPrice() != null) {
            return new ResolvedUnitPrices(itemDto.getUnitPrice(), null);
        }
        if (saudaProduct == null || saudaProduct.getUnitPricePerQuintal() == null) {
            return new ResolvedUnitPrices(null, null);
        }
        if (saudaProduct.getType() != null && saudaProduct.getType().equalsIgnoreCase("BAG")) {
            return new ResolvedUnitPrices(null, saudaProduct.getUnitPricePerQuintal());
        }
        return new ResolvedUnitPrices(saudaProduct.getUnitPricePerQuintal(), null);
    }

    private record ResolvedUnitPrices(BigDecimal quintalPrice, BigDecimal bagPrice) {}

    private Optional<ProductBagMapping> getProductBagMappingForItem(ChallanItem item) {
        return directSaudaProductRepo.findById(item.getSaudaItemId())
                .flatMap(sp -> productBagMappingRepo.findByIdAndDeletedFalse(sp.getProductId())
                        .or(() -> productBagMappingRepo.findById(sp.getProductId())));
    }

    private void populateChallanItemPrices(ChallanItem item, ChallanItemDTO itemDTO, DirectSaudaProduct saudaProduct) {
        ResolvedUnitPrices prices = new ResolvedUnitPrices(item.getUnitPrice(), item.getUnitPriceInBags());
        if (prices.quintalPrice() == null && prices.bagPrice() == null && saudaProduct != null) {
            prices = resolveInitialUnitPrices(ChallanItemDTO.builder().build(), saudaProduct);
        }

        ResolvedUnitPrices finalPrices = prices;
        ResolvedUnitPrices resolved = getProductBagMappingForItem(item)
                .map(mapping -> deriveBothUnitPrices(finalPrices.quintalPrice(), finalPrices.bagPrice(), mapping))
                .orElse(prices);

        itemDTO.setUnitPrice(resolved.quintalPrice());
        itemDTO.setUnitPriceInBags(resolved.bagPrice());
        itemDTO.setLineAmount(calculateChallanItemLineAmount(item));
    }

    /**
     * Applies quantity updates on a challan line using bag-mapping conversion when available.
     */
    private void applyChallanItemQuantityUpdate(ChallanItem item, BigDecimal quantityToDispatch, BigDecimal quantityToDispatchInBags) {
        ChallanItemDTO pseudoRequest = ChallanItemDTO.builder()
                .quantityToDispatch(quantityToDispatch)
                .quantityToDispatchInBags(quantityToDispatchInBags)
                .build();

        Optional<ProductBagMapping> mapping = getProductBagMappingForItem(item);

        if (mapping.isPresent()) {
            resolveAndSetQuantities(item, pseudoRequest, mapping.get());
            return;
        }

        if (quantityToDispatch != null) {
            item.setQuantityToDispatch(quantityToDispatch);
        }
        if (quantityToDispatchInBags != null) {
            item.setQuantityToDispatchInBags(quantityToDispatchInBags);
        }
    }

    /**
     * Ensures qty-to-dispatch (quintal) does not exceed delivered qty (converted to quintal).
     */
    private void assertChallanItemQuantityWithinDelivered(ChallanItem item) throws InvalidArgumentException {
        BigDecimal deliveredQuintal = getDeliveredQuantityInQuintal(item);
        if (deliveredQuintal.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        BigDecimal qtyToDispatch = Objects.requireNonNullElse(item.getQuantityToDispatch(), BigDecimal.ZERO);
        if (qtyToDispatch.compareTo(deliveredQuintal) > 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess(
                    "DeliveryChallanService.challanItem.quantityExceedsDelivered.message", null));
        }
    }

    private BigDecimal getDeliveredQuantityInQuintal(ChallanItem item) {
        BigDecimal deliveredBags = Objects.requireNonNullElse(item.getActualDeliveredQuantity(), BigDecimal.ZERO);
        if (deliveredBags.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return directSaudaProductRepo.findById(item.getSaudaItemId())
                .flatMap(dsp -> productBagMappingRepo.findByIdAndDeletedFalse(dsp.getProductId())
                        .or(() -> productBagMappingRepo.findById(dsp.getProductId())))
                .map(mapping -> {
                    Double bagWeight = mapping.getBagWeight();
                    boolean hasBagWeight = bagWeight != null && bagWeight > 0;
                    if (!hasBagWeight) {
                        return deliveredBags;
                    }
                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getQuintalValueFromBag(deliveredBags, bw, npu);
                })
                .orElse(deliveredBags);
    }

    private BigDecimal calculateChallanItemLineAmount(ChallanItem item) {
        boolean isBagProduct = getProductBagMappingForItem(item)
                .map(m -> m.getBagWeight() != null && m.getBagWeight() > 0)
                .orElse(false);

        if (isBagProduct) {
            BigDecimal pricePerBag = item.getUnitPriceInBags();
            BigDecimal qtyBags = Objects.requireNonNullElse(item.getQuantityToDispatchInBags(), BigDecimal.ZERO);
            if (pricePerBag != null && qtyBags.compareTo(BigDecimal.ZERO) > 0) {
                return pricePerBag.multiply(qtyBags);
            }
        }

        BigDecimal pricePerQuintal = Objects.requireNonNullElse(item.getUnitPrice(), BigDecimal.ZERO);
        BigDecimal qtyQuintal = Objects.requireNonNullElse(item.getQuantityToDispatch(), BigDecimal.ZERO);
        return pricePerQuintal.multiply(qtyQuintal);
    }

    private ChallanTotals recalculateChallanTotals(DeliveryChallan challan) {
        List<ChallanItem> items = challanItemRepo.findByDeliveryChallanIdAndDeletedFalse(challan.getId());
        BigDecimal totalQuintal = BigDecimal.ZERO;
        BigDecimal totalBags = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ChallanItem item : items) {
            totalQuintal = totalQuintal.add(resolveChallanItemQuantityInQuintal(item));
            totalBags = totalBags.add(resolveChallanItemQuantityInBags(item));
            totalAmount = totalAmount.add(calculateChallanItemLineAmount(item));
        }
        // Canonical convention: totalQuantity is in QUINTAL, globalQuantity holds the BAG count.
        challan.setTotalQuantity(totalQuintal);
        challan.setGlobalQuantity(totalBags);
        challan.setTotalAmount(totalAmount);
        deliveryChallanRepo.save(challan);
        return new ChallanTotals(totalQuintal, totalAmount);
    }

    private Map<Long, BigDecimal> resolveActualDeliveredByChallanItemId(Long challanId, List<ChallanItem> items) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> deliveredByProductId = loadDeliveredQuantityByProductIdForChallan(challanId);
        if (!deliveredByProductId.isEmpty()) {
            List<ChallanLine> lines = buildChallanLinesForAllocation(items);
            return ChallanDeliveredQuantityAllocator.allocate(lines, deliveredByProductId);
        }
        return ChallanDeliveredQuantityAllocator.reallocateFromStoredValues(
                items,
                item -> directSaudaProductRepo.findById(item.getSaudaItemId())
                        .map(DirectSaudaProduct::getProductId)
                        .orElse(null),
                this::resolveChallanItemQuantityInBags);
    }

    private List<ChallanLine> buildChallanLinesForAllocation(List<ChallanItem> items) {
        List<ChallanLine> lines = new ArrayList<>();
        for (ChallanItem item : items) {
            if (item.getId() == null || item.getSaudaItemId() == null) {
                continue;
            }
            directSaudaProductRepo.findById(item.getSaudaItemId()).ifPresent(dsp -> lines.add(
                    new ChallanLine(item.getId(), dsp.getProductId(), resolveChallanItemQuantityInBags(item))));
        }
        return lines;
    }

    private Map<Long, BigDecimal> loadDeliveredQuantityByProductIdForChallan(Long challanId) {
        if (challanId == null || dispatchDeliveryRepo == null) {
            return Map.of();
        }
        List<Long> dispatchIds = dispatchDeliveryRepo.findAllByChallanIdAndDeletedFalse(challanId).stream()
                .map(DispatchDelivery::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (dispatchIds.isEmpty() || deliveryLogRepo == null || dispatchProductsRecordRepo == null) {
            return Map.of();
        }
        List<DeliveryLog> logs = deliveryLogRepo.findAllByDispatchDeliveryIdIn(dispatchIds);
        if (logs.isEmpty()) {
            return Map.of();
        }
        List<Long> logIds = logs.stream().map(DeliveryLog::getId).filter(Objects::nonNull).toList();
        if (logIds.isEmpty()) {
            return Map.of();
        }
        return dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(logIds).stream()
                .collect(Collectors.groupingBy(
                        DispatchProductsRecord::getProductId,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                r -> ChallanDeliveredQuantityAllocator.nullSafe(r.getQuantity()),
                                BigDecimal::add)));
    }

    /**
     * Resolves dispatch quantity in Quintal for challan totals and sauda balance checks.
     * Uses {@code quantityToDispatch} (Quintal) when present; otherwise derives quintal from bags.
     */
    private BigDecimal resolveChallanItemQuantityInQuintal(ChallanItem item) {
        if (item.getQuantityToDispatch() != null) {
            return item.getQuantityToDispatch();
        }
        BigDecimal inBags = item.getQuantityToDispatchInBags();
        if (inBags == null || item.getSaudaItemId() == null) {
            return BigDecimal.ZERO;
        }
        return directSaudaProductRepo.findById(item.getSaudaItemId())
                .flatMap(dsp -> productBagMappingRepo.findById(dsp.getProductId()))
                .map(mapping -> {
                    Double bagWeight = mapping.getBagWeight();
                    if (bagWeight == null || bagWeight <= 0) {
                        return inBags;
                    }
                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getQuintalValueFromBag(inBags, bw, npu);
                })
                .orElse(inBags);
    }

    /**
     * Resolves dispatch quantity in bags for challan totals and sauda balance checks.
     * Uses {@code quantityToDispatchInBags} when present; otherwise derives bags from quintal.
     */
    private BigDecimal resolveChallanItemQuantityInBags(ChallanItem item) {
        if (item.getQuantityToDispatchInBags() != null) {
            return item.getQuantityToDispatchInBags();
        }
        BigDecimal inQuintal = item.getQuantityToDispatch();
        if (inQuintal == null || item.getSaudaItemId() == null) {
            return BigDecimal.ZERO;
        }
        return directSaudaProductRepo.findById(item.getSaudaItemId())
                .flatMap(dsp -> productBagMappingRepo.findById(dsp.getProductId()))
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
    }

    private record ChallanTotals(BigDecimal totalQuantity, BigDecimal totalAmount) {}

    /**
     * Marks the challan DISPATCHED when every line has delivered qty (quintal) &gt;= qty to dispatch (quintal).
     */
    private void updateChallanStatusIfFullyDispatched(DeliveryChallan challan) {
        try {
            List<ChallanItem> items = challanItemRepo.findByDeliveryChallanIdAndDeletedFalse(challan.getId());
            if (items.isEmpty()) {
                return;
            }

            boolean allDelivered = items.stream().allMatch(item -> {
                BigDecimal requiredQuintal = Objects.requireNonNullElse(item.getQuantityToDispatch(), BigDecimal.ZERO);
                if (requiredQuintal.compareTo(BigDecimal.ZERO) <= 0) {
                    return false;
                }
                BigDecimal deliveredQuintal = getDeliveredQuantityInQuintal(item);
                return deliveredQuintal.compareTo(requiredQuintal) >= 0;
            });

            if (allDelivered && !DispatchStatus.DISPATCHED.equals(challan.getStatus())) {
                challan.setStatus(DispatchStatus.DISPATCHED);
                deliveryChallanRepo.save(challan);
                log.info("Challan {} auto-updated to DISPATCHED – delivered qty >= qty to dispatch (quintal)", challan.getId());
            }
        } catch (Exception e) {
            log.warn("Failed to auto-update challan status for challanId={}: {}", challan.getId(), e.getMessage());
        }
    }
}

